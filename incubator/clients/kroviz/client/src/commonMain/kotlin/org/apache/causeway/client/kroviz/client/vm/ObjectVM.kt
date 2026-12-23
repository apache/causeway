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

/**
 * Base class of the platform independent view models.
 *
 * A view model describes *what to render* without any reference to a
 * UI toolkit: the decoders of this package turn RESTful Objects
 * representations (see `:model`) into them, and the front ends (the
 * Vaadin client today, the KVision client in the future) map them to
 * their own components.
 */
abstract class ViewModel

/**
 * Rendering counterpart of the `object` representation.
 *
 * [objectId] is the absolute URL of the object (the `self` link), so
 * that the view can be re-fetched or refreshed with the same URL.
 */
class ObjectVM(
    val title: String,
    val objectId: String,
    val domainType: String,
    val isService: Boolean = false,
    val isPersistent: Boolean = false,
    val properties: List<PropertyVM> = emptyList(),
    val actions: List<ActionVM> = emptyList(),
    val collections: List<CollectionVM> = emptyList()
) : ViewModel() {

    val hasNoMembers: Boolean
        get() = properties.isEmpty() && actions.isEmpty() && collections.isEmpty()
}

/**
 * Rendering counterpart of a `property` member.
 *
 * [value] is the raw, decoded value (`null`, [kotlin.Int]/[kotlin.Long]
 * for numerics, [kotlin.String], or a `Link` for association
 * properties - cf. [isLink]/[linkHref]).  Formatting for display is
 * left to the front end.
 */
class PropertyVM(
    val name: String,
    val type: String,
    val value: Any?,
    val isReadOnly: Boolean,
    val disabledReason: String = "",
    val isLink: Boolean = false,
    val linkHref: String? = null
) : ViewModel()

/**
 * A single argument of an [ActionVM].  The action *description*
 * (fetched from [ActionVM.detailsUrl]) is the source for the
 * [hint]; the wire format carries no type information for
 * parameters.
 */
class ArgumentVM(
    val name: String,
    val hint: String = ""
) : ViewModel()

/**
 * Rendering counterpart of an `action` member.
 *
 * [detailsUrl] points at the action description, from which
 * [RestfulClient.actionArguments] retrieves the [ArgumentVM]s to
 * prompt for; [invokeUrl] is the link the action is invoked on.
 */
class ActionVM(
    val name: String,
    val friendlyName: String,
    val detailsUrl: String = "",
    val invokeUrl: String = "",
    val arguments: List<ArgumentVM> = emptyList()
) : ViewModel()

/**
 * One element of a [CollectionVM].
 *
 * [ObjectItem] carries a decoded (lightweight) object plus the first
 * property values, which the front end can use as grid columns.
 * [LinkItem] is used when the collection element is only known as a
 * link (the typical case for the `value` links of an
 * `object-collection` representation).
 */
sealed class CollectionItem : ViewModel() {

    abstract val title: String
    abstract val href: String

    class ObjectItem(
        val objectVM: ObjectVM,
        val memberValues: List<String> = emptyList(),
        override val title: String = objectVM.title,
        override val href: String = objectVM.objectId
    ) : CollectionItem()

    class LinkItem(
        override val title: String,
        override val href: String
    ) : CollectionItem()
}

/**
 * Rendering counterpart of the `collection` member /
 * `object-collection` representation.
 */
class CollectionVM(
    val name: String,
    val elementType: String,
    val items: List<CollectionItem> = emptyList(),
    val selfUrl: String = ""
) : ViewModel()

/**
 * The outcome of invoking an action.
 */
sealed class ActionResultVM : ViewModel() {

    /** The action returned a domain object (rendered/navigated by the front end). */
    data class ObjectResult(val objectVM: ObjectVM) : ActionResultVM()

    /** The action returned a scalar value. */
    data class ScalarResult(val value: Any?) : ActionResultVM()

    /** The action returned a list of objects. */
    object ListResult : ActionResultVM()

    /** The action returned no value (void). */
    object VoidResult : ActionResultVM()
}