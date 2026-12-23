/*
 *  Licensed to the Apache Software Foundation (ASF) under one or more
 *  contributor license agreements.  See the NOTICE file distributed with
 *  this work for additional information regarding copyright ownership.
 *  The ASF licenses this file to you under the Apache License, Version 2.0
 *  (the "License"); you may not use this file except in compliance with
 *  the License.  You may obtain a copy of the License at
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
package org.apache.causeway.client.vaadin.ui

import com.vaadin.flow.component.Component
import com.vaadin.flow.component.grid.Grid
import com.vaadin.flow.dom.Element

/** All descendants of this component (children, grandchildren, ...). */
fun Component.descendants(): List<Component> =
    generateSequence(children.toList()) { level ->
        val next = level.flatMap { it.children.toList() }
        if (next.isEmpty()) null else next
    }.flatten().toList()

/**
 * A debug-style dump of the element tree of this component: one line per
 * element, indented by depth, with the element's own text in parentheses.
 */
fun Component.toStringTree(): String =
    buildString {
        element.appendTree(this)
    }

private fun Element.appendTree(sb: StringBuilder, depth: Int = 0) {
    repeat(depth) { sb.append("  ") }
    if (isTextNode()) {
        val text = this.text.orEmpty().trim()
        if (text.isNotEmpty()) sb.append(text)
    } else {
        sb.append(tag)
        val text = this.text.orEmpty().trim()
        if (text.isNotEmpty()) sb.append("($text)")
    }
    sb.append('\n')
    children.forEach { it.appendTree(sb, depth + 1) }
}

/** All items of the data view of a [Grid], as a list. */
val <T> Grid<T>.items: List<T> get() = listDataView.items.toList()