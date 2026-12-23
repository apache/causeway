/*
 *  Licensed to the Apache Software Foundation (ASF) under one
 *  or more contributor license agreements.  See the NOTICE file
 *  distributed with this work for additional information
 *  regarding copyright ownership.  The ASF licenses this file
 *  to you under the Apache License, Version 2.0 (the
 *  "License"); you may not use this file except in compliance
 *  with the License.  You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing,
 *  software distributed under the License is distributed on an
 *  "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 *  KIND, either express or implied.  See the License for the
 *  specific language governing permissions and limitations
 *  under the License.
 */
package org.apache.causeway.client.kroviz.client.vm

import kotlinx.serialization.SerializationException
import org.apache.causeway.client.kroviz.client.JsonSupport
import org.apache.causeway.client.kroviz.to.Collection
import org.apache.causeway.client.kroviz.to.Link
import org.apache.causeway.client.kroviz.to.Member
import org.apache.causeway.client.kroviz.to.MemberType
import org.apache.causeway.client.kroviz.to.Relation
import org.apache.causeway.client.kroviz.to.Represention
import org.apache.causeway.client.kroviz.to.ResultObject
import org.apache.causeway.client.kroviz.to.ResultType
import org.apache.causeway.client.kroviz.to.ResultValue
import org.apache.causeway.client.kroviz.to.TObject

/**
 * Turns RESTful Objects representations into the view models of this
 * package.
 *
 * [fetch] is an optional body fetcher (absolute URL to raw JSON body);
 * when present, collection members and their elements can be enriched
 * with the first property values of the elements.  Without [fetch] the
 * same decoders work on a single response body only, which is also
 * what the unit tests rely on.
 */
class ObjectDecoder(
    private val fetch: ((url: String) -> String)? = null
) {

    // ------------------------------------------------------------------
    // object
    // ------------------------------------------------------------------

    fun decodeObject(body: String): ObjectVM {
        val to = JsonSupport.json.decodeFromString<TObject>(body)
        return toObjectVM(to)
    }

    fun toObjectVM(to: TObject): ObjectVM {
        val self = to.links.firstOrNull { it.relation() == Relation.SELF }
        return ObjectVM(
            title = to.title.ifEmpty { self?.title.orEmpty() },
            objectId = self?.href.orEmpty(),
            domainType = to.domainType,
            isService = to.extensions.isService,
            isPersistent = to.extensions.isPersistent,
            properties = to.members.values
                .filter { it.memberType == MemberType.PROPERTY.type }
                .map { it.toPropertyVM() },
            actions = to.members.values
                .filter { it.memberType == MemberType.ACTION.type }
                .map { it.toActionVM() },
            collections = to.members.values
                .filter { it.memberType == MemberType.COLLECTION.type }
                .map { it.toCollectionVM() }
        )
    }

    private fun Member.toPropertyVM(): PropertyVM {
        val linkValue = (value?.content as? Link)
        return PropertyVM(
            name = id,
            type = extensions?.xCausewayFormat
                ?: (format.ifEmpty { type.orEmpty() }),
            value = value?.content,
            isReadOnly = isReadOnly(),
            disabledReason = disabledReason,
            isLink = linkValue != null,
            linkHref = linkValue?.href
        )
    }

    private fun Member.toActionVM(): ActionVM {
        val details = links.firstOrNull { it.relation() == Relation.DETAILS }
        val friendlyName = extensions?.getFriendlyName().orEmpty()
        return ActionVM(
            name = id,
            friendlyName = friendlyName.ifEmpty { id },
            detailsUrl = details?.href.orEmpty(),
            invokeUrl = getInvokeLink()?.href.orEmpty()
        )
    }

    // ------------------------------------------------------------------
    // collection
    // ------------------------------------------------------------------

    fun decodeCollection(body: String): CollectionVM {
        val c = JsonSupport.json.decodeFromString<Collection>(body)
        val self = c.links.firstOrNull { it.relation() == Relation.SELF }
        val describedBy = c.links.firstOrNull {
            it.relation() == Relation.DESCRIBED_BY &&
                it.representation() == Represention.COLLECTION_DESCRIPTION
        }
        val memberTemplate = describedBy?.let { memberTemplate(it.href) }
        return CollectionVM(
            name = c.extensions.getFriendlyName().ifEmpty { c.id },
            elementType = self?.simpleType().orEmpty(),
            items = c.value.map { link -> decodeItem(link, memberTemplate) },
            selfUrl = self?.href.orEmpty()
        )
    }

    /** The `collection` members of a `TObject`, fetched via [fetch] when available. */
    private fun Member.toCollectionVM(): CollectionVM {
        val href = links.firstOrNull { it.relation() == Relation.SELF }?.href.orEmpty()
        val name = extensions?.getFriendlyName().orEmpty().ifEmpty { id }
        val body = if (href.isNotEmpty()) fetch?.invoke(href) else null
        return try {
            body?.let { decodeCollection(it) }
                ?: CollectionVM(name = name, elementType = "", selfUrl = href)
        } catch (e: SerializationException) {
            CollectionVM(name = name, elementType = "", selfUrl = href)
        }
    }

    /** The `describedby` response of a collection is a member template for its elements. */
    private fun memberTemplate(describedByUrl: String): TObject? {
        val body = fetch?.invoke(describedByUrl) ?: return null
        return try {
            JsonSupport.json.decodeFromString<TObject>(body)
        } catch (e: SerializationException) {
            null
        }
    }

    private fun decodeItem(link: Link, memberTemplate: TObject?): CollectionItem {
        // enrich via the describedby member template, when a fetcher is available
        val detailsUrl = memberTemplate?.members?.get(link.name())
            ?.links
            ?.firstOrNull { it.relation() == Relation.DETAILS }
            ?.href
        val objectBody = detailsUrl?.let { fetch?.invoke(it) }
        val enriched = objectBody?.let {
            try {
                val vm = toObjectVM(JsonSupport.json.decodeFromString<TObject>(it))
                CollectionItem.ObjectItem(
                    objectVM = vm,
                    memberValues = vm.properties.take(1).map { p -> p.value?.toString().orEmpty() }
                )
            } catch (e: SerializationException) {
                null
            }
        }
        return enriched ?: CollectionItem.LinkItem(
            title = link.title,
            href = link.href
        )
    }

    // ------------------------------------------------------------------
    // action result
    // ------------------------------------------------------------------

    /**
     * Decodes an `action-result` response.  Causeway sends either a
     * `resultobject`/`domainobject` shaped body or a `resultvalue`
     * (`scalarvalue`/`list`) shaped one; the first is tried first,
     * the second as a fallback.
     */
    fun decodeActionResult(body: String): ActionResultVM {
        val s = body.trim()
        if (s.isEmpty() || s == "null") {
            return ActionResultVM.VoidResult
        }

        val asObject = runCatching { JsonSupport.json.decodeFromString<ResultObject>(s) }.getOrNull()
        if (asObject != null) {
            return when (asObject.resulttype) {
                ResultType.DOMAINOBJECT.type -> {
                    val r = asObject.result
                    if (r != null) {
                        ActionResultVM.ObjectResult(toNavigationObjectVM(r))
                    } else {
                        ActionResultVM.VoidResult
                    }
                }
                else -> ActionResultVM.VoidResult
            }
        }

        val asValue = JsonSupport.json.decodeFromString<ResultValue>(s)
        return when (asValue.resulttype) {
            ResultType.SCALARVALUE.type ->
                ActionResultVM.ScalarResult(asValue.result?.value?.content)
            ResultType.DOMAINOBJECT.type -> {
                // the value of a domain-object result is the link to the object
                val link = asValue.result?.value?.content as? Link
                if (link != null) {
                    ActionResultVM.ObjectResult(
                        ObjectVM(
                            title = link.title.ifEmpty { link.name() },
                            objectId = link.href,
                            domainType = link.simpleType()
                        )
                    )
                } else {
                    ActionResultVM.VoidResult
                }
            }
            else -> ActionResultVM.ListResult
        }
    }

    /**
     * A domain object in an action result is only known by its links
     * (plus title/type/instanceId) - no members; that is exactly what
     * a front end needs to navigate to the object.
     */
    private fun toNavigationObjectVM(r: org.apache.causeway.client.kroviz.to.ResultObjectResult): ObjectVM {
        val self = r.links.firstOrNull { it.relation() == Relation.SELF }
        return ObjectVM(
            title = r.title.ifEmpty { self?.title.orEmpty() },
            objectId = self?.href ?: r.instanceId.toString(),
            domainType = r.domainType
        )
    }
}