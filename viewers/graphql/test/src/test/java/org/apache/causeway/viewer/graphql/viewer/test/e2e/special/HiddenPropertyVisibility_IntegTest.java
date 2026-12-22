/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

package org.apache.causeway.viewer.graphql.viewer.test.e2e.special;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import org.springframework.test.context.ActiveProfiles;

import org.apache.causeway.viewer.graphql.viewer.test.e2e.Abstract_IntegTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regression tests for the GraphQL visibility bypasses on rich- and simple-schema read resolvers
 * that do not consult the "is this member hidden?" check before invoking domain code:
 *
 * <ul>
 *     <li>the rich-schema property resolver ({@code RichAssociationGet#fetchData}, which also backs
 *     the rich LOB {@code get} sub-fields) and the simple-schema LOB resolvers, which do not check
 *     visibility before invoking the domain getter — see {@code StaffMember#getHiddenPhoto}, a
 *     member hidden via {@code @PropertyLayout(hidden = Where.EVERYWHERE)} that always yields a
 *     Blob named {@code hidden.pdf} containing {@code CONFIDENTIAL_RESOURCE_CONTENT};</li>
 *     <li>the rich-schema choices/autoComplete/default resolvers of hidden members
 *     ({@code RichPropertyChoices}, {@code RichPropertyAutoComplete(Window)},
 *     {@code RichActionParamsParamChoices}, {@code RichActionParamsParamDefault},
 *     {@code RichActionParamsParamAutoComplete(Window)}), which invoke the domain supporting
 *     methods without checking member visibility — see {@code Department#getHiddenHead} (hidden
 *     property) and {@code AdminMenu#hiddenSecretAction} (hidden action).</li>
 * </ul>
 */
@Order(66)
@ActiveProfiles("test")
public class HiddenPropertyVisibility_IntegTest extends Abstract_IntegTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Rich schema: {@code hiddenPhoto { get { ... } }} is resolved by
     * {@code RichAssociationGet#fetchData} and the rich LOB sub-field fetchers, which check
     * whether the property is hidden and raise a {@code HiddenException} if it is, so GraphQL
     * returns the {@code get} field nulled out and its sub-fields are absent rather than null.
     */
    @Test
    void rich_schema_hidden_property_get_does_not_disclose_value() {
        var response = submit();
        var root = objectMapper.readTree(response);
        var hiddenPhoto = root.at("/data/rich/university_dept_Staff/findStaffMemberByName/invoke/results/hiddenPhoto");

        assertThat(hiddenPhoto.get("hidden").booleanValue())
                .as("sanity check: the property is declared hidden")
                .isTrue();
        assertThat(response)
                .as("rich 'get' on a hidden property must not disclose metadata or content")
                .doesNotContain("hidden.pdf")
                .doesNotContain("CONFIDENTIAL_RESOURCE_CONTENT");
        assertThat(isNullOrEmpty(hiddenPhoto.at("/get/name")))
                .as("hidden blob metadata must not be readable via rich 'get'")
                .isTrue();
        assertThat(isNullOrEmpty(hiddenPhoto.at("/get/mimeType")))
                .as("hidden blob mimeType must not be readable via rich 'get'")
                .isTrue();
        assertThat(isNullOrEmpty(hiddenPhoto.at("/get/byteLength")))
                .as("hidden blob byteLength must not be readable via rich 'get'")
                .isTrue();
        assertThat(isNullOrEmpty(hiddenPhoto.at("/get/bytes")))
                .as("hidden blob content/url must not be readable via rich 'get'")
                .isTrue();
    }

    /**
     * Simple schema: {@code hiddenPhoto { name mimeType bytes }} is resolved by
     * {@code SimpleProperty#fetchData} and {@code SimplePropertyLobAbstract#fetchDataFromLob},
     * both of which check member visibility and raise a {@code HiddenException} for a hidden
     * member, so GraphQL returns the {@code hiddenPhoto} field nulled out and the sub-fields
     * are absent rather than null.
     */
    @Test
    void simple_schema_hidden_lob_read_does_not_disclose_metadata() {
        var response = submit();
        var root = objectMapper.readTree(response);
        var hiddenPhoto = root.at("/data/simple/university_dept_Staff/findStaffMemberByName/hiddenPhoto");

        assertThat(response)
                .as("simple-schema read of a hidden blob must not disclose metadata or content")
                .doesNotContain("hidden.pdf")
                .doesNotContain("CONFIDENTIAL_RESOURCE_CONTENT");
        assertThat(isNullOrEmpty(hiddenPhoto.at("/name")))
                .as("hidden blob metadata must not be readable via the simple schema")
                .isTrue();
        assertThat(isNullOrEmpty(hiddenPhoto.at("/mimeType")))
                .as("hidden blob mimeType must not be readable via the simple schema")
                .isTrue();
        assertThat(isNullOrEmpty(hiddenPhoto.at("/bytes")))
                .as("hidden blob content/url must not be readable via the simple schema")
                .isTrue();
    }

    /**
     * Rich schema: {@code hiddenHead { choices { ... } autoComplete(search: ...) { ... } }} on a
     * hidden property is resolved by {@code RichPropertyChoices} and {@code RichPropertyAutoComplete}
     * (resp. {@code RichPropertyAutoCompleteWindow}), which invoke {@code choicesHiddenHead} and
     * {@code autoCompleteHiddenHead} without checking whether the property is hidden.
     */
    @Test
    void rich_schema_hidden_property_choices_and_autocomplete_do_not_disclose_data() {
        var response = submit();
        var root = objectMapper.readTree(response);
        var hiddenHead = root.at("/data/rich/university_dept_Departments/findDepartmentByName/invoke/results/hiddenHead");

        assertThat(hiddenHead.get("hidden").booleanValue())
                .as("sanity check: the property is hidden")
                .isTrue();
        assertThat(response)
                .as("choices/autoComplete on a hidden property must not disclose its domain data")
                .doesNotContain("Dr. Barney Jones");
        assertThat(isNullOrEmpty(hiddenHead.at("/choices")))
                .as("hidden property choices must not be readable")
                .isTrue();
        assertThat(isNullOrEmpty(hiddenHead.at("/autoComplete")))
                .as("hidden property autoComplete must not be readable")
                .isTrue();
    }

    /**
     * Rich schema: {@code params { secretParam { choices default } secretHead { autoComplete } }}
     * on the hidden action {@code AdminMenu#hiddenSecretAction} is resolved by
     * {@code RichActionParamsParamChoices}, {@code RichActionParamsParamDefault} and
     * {@code RichActionParamsParamAutoComplete} (resp. {@code ...Window}), which invoke the
     * supporting methods of the hidden action without checking whether the action is visible.
     */
    @Test
    void rich_schema_hidden_action_param_choices_default_and_autocomplete_do_not_disclose_data() {
        var response = submit();
        var root = objectMapper.readTree(response);
        var hiddenAction = root.at("/data/rich/university_admin_AdminMenu/hiddenSecretAction");

        assertThat(hiddenAction.get("hidden").booleanValue())
                .as("sanity check: the action is hidden")
                .isTrue();
        assertThat(response)
                .as("choices/default/autoComplete on a hidden action must not disclose its domain data")
                .doesNotContain("SECRET_CHOICE_XYZ")
                .doesNotContain("SECRET_DEFAULT_XYZ")
                .doesNotContain("Dr. Barney Jones");
        assertThat(isNullOrEmpty(hiddenAction.at("/params/secretParam/choices")))
                .as("hidden action parameter choices must not be readable")
                .isTrue();
        assertThat(hiddenAction.at("/params/secretParam/default").isNull())
                .as("hidden action parameter default must not be readable")
                .isTrue();
        assertThat(isNullOrEmpty(hiddenAction.at("/params/secretHead/autoComplete")))
                .as("hidden action parameter autoComplete must not be readable")
                .isTrue();
    }

    private static boolean isNullOrEmpty(final JsonNode node) {
        return node.isNull() || node.isMissingNode() || (node.isArray() && node.isEmpty());
    }
}