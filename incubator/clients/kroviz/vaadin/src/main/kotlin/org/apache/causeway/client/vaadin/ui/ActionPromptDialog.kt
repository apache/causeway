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

import com.vaadin.flow.component.button.Button
import com.vaadin.flow.component.dialog.Dialog
import com.vaadin.flow.component.html.Div
import com.vaadin.flow.component.html.Label
import com.vaadin.flow.component.notification.Notification
import com.vaadin.flow.component.textfield.TextField
import org.apache.causeway.client.kroviz.client.RestfulClient
import org.apache.causeway.client.kroviz.client.vm.ActionResultVM
import org.apache.causeway.client.kroviz.client.vm.ActionVM
import org.apache.causeway.client.kroviz.client.vm.ArgumentVM

/**
 * Prompts for the arguments of an [ActionVM] (all arguments as plain
 * text fields, only the filled ones are sent) and invokes the action.
 *
 * @param onInvoked called with the [ActionResultVM] once the action has
 *                  been invoked successfully
 */
class ActionPromptDialog(
    private val restfulClient: RestfulClient,
    private val action: ActionVM,
    arguments: List<ArgumentVM>,
    private val onInvoked: (ActionResultVM) -> Unit
) {

    private val dialog = Dialog()
    private val fields = arguments.map { argument ->
        val field = TextField().apply {
            placeholder = argument.hint.ifEmpty { argument.name }
            label = argument.name
        }
        field to argument
    }

    /** Opens the dialog. */
    fun open() {
        dialog.setHeaderTitle("Action: ${action.friendlyName.ifEmpty { action.name }}")
        val form = Div()
        fields.forEach { (field, argument) ->
            form.add(Label(argument.hint.ifEmpty { argument.name }), field)
        }
        dialog.add(form)

        val invoke = Button("Invoke") {
            val filled = fields.filter { it.first.value.isNotBlank() }
            val argumentsJson = if (filled.isEmpty()) {
                null
            } else {
                buildString {
                    append('{')
                    filled.forEachIndexed { index, (field, argument) ->
                        if (index > 0) append(',')
                        append('"').append(argument.name).append("\":\"")
                            .append(field.value.replace("\"", "\\\""))
                            .append('"')
                    }
                    append('}')
                }
            }
            try {
                val result = restfulClient.invoke(action.invokeUrl, argumentsJson)
                dialog.close()
                onInvoked(result)
            } catch (e: Exception) {
                Notification.show("Action '${action.name}' failed: ${e.message}")
            }
        }
        dialog.add(invoke)
        dialog.open()
    }
}