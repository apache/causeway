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
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package org.apache.causeway.viewer.graphql.viewer.test.e2e.special;

import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ActiveProfiles;

import org.apache.causeway.viewer.graphql.viewer.test.e2e.Abstract_IntegTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Companion to {@code SimpleVisibility_IntegTest}, checking whether the same
 * member-level visibility bypass also exists in the GraphQL viewer's <i>rich</i>
 * schema.
 *
 * <p>
 * This is <b>beyond</b> the original report (which is about the simple schema),
 * and is included as an additional observation: the fix commit
 * {@code c01d1a459ee} (CAUSEWAY-4050) only hardened the simple schema.
 * </p>
 *
 * <p>
 * The methods assert the <b>desired</b> (secure) behaviour and are expected to
 * fail while the rich-schema read resolvers
 * ({@code RichAssociationGet}/{@code RichPropertyGetBlobAbstract}/
 * {@code RichPropertyGetClobAbstract}) do not evaluate {@code isVisible()}.
 * </p>
 *
 * <p>
 * The {@code hidden*Choices}/{@code hidden*AutoComplete}/{@code hidden*Default}
 * methods cover the CWE-863 report (dec16): the rich-schema choices/
 * autoComplete/default resolvers for hidden properties and hidden action
 * parameters must also honour the framework's {@code isVisible()} consent.
 * </p>
 */
//NOT USING @Transactional since we are running server within same transaction otherwise
@Order(61)
@ActiveProfiles("test")
public class RichVisibility_IntegTest extends Abstract_IntegTest {

    /**
     * Rich schema: a regular (non-LOB) property hidden via {@code hideXxx()}.
     */
    @Test
    void hiddenPropertyIsNotReadable() {
        var response = submit("hiddenProperty");

        assertThat(response)
                .contains("StaffMember#hiddenName");
        assertThat(response)
                .doesNotContain("CONFIDENTIAL_MEMBER_NAME");
    }

    /**
     * Rich schema: metadata (name, mimeType) of a hidden Blob property.
     */
    @Test
    void hiddenBlobPropertyMetadataIsNotReadable() {
        var response = submit("hiddenBlobProperty");

        assertThat(response)
                .contains("StaffMember#hiddenPhoto");
        assertThat(response)
                .doesNotContain("hidden.pdf")
                .doesNotContain("application/pdf");
    }

    /**
     * Rich schema: choices of a hidden property must not be readable (CWE-863,
     * dec16 report). The property is an enum, so the choices are automatic.
     */
    @Test
    void hiddenPropertyChoicesIsNotReadable() {
        var response = submit("hiddenPropertyChoices");

        assertThat(response)
                .contains("StaffMember#hiddenGrade");
        assertThat(response)
                .doesNotContain("RESEARCH_ASSISTANT");
    }

    /**
     * Rich schema: autoComplete of a hidden property must not be readable
     * (CWE-863, dec16 report).
     */
    @Test
    void hiddenPropertyAutoCompleteIsNotReadable() {
        var response = submit("hiddenPropertyAutoComplete");

        assertThat(response)
                .contains("StaffMember#hiddenGrade");
        assertThat(response)
                .doesNotContain("PROFESSOR");
    }

    /**
     * Rich schema: choices of a parameter of a hidden action must not be
     * readable (CWE-863, dec16 report).
     */
    @Test
    void hiddenActionParamChoicesIsNotReadable() {
        var response = submit("hiddenActionParamChoices");

        assertThat(response)
                .contains("AdminMenu#hiddenAction");
        assertThat(response)
                .doesNotContain("SECRET_CHOICE_XYZ");
    }

    /**
     * Rich schema: default of a parameter of a hidden action must not be
     * readable (CWE-863, dec16 report).
     */
    @Test
    void hiddenActionParamDefaultIsNotReadable() {
        var response = submit("hiddenActionParamDefault");

        assertThat(response)
                .contains("AdminMenu#hiddenAction");
        assertThat(response)
                .doesNotContain("SECRET_DEFAULT_XYZ");
    }

    /**
     * Rich schema: autoComplete of a parameter of a hidden action must not be
     * readable (CWE-863, dec16 report).
     */
    @Test
    void hiddenActionParamAutoCompleteIsNotReadable() {
        var response = submit("hiddenActionParamAutoComplete");

        assertThat(response)
                .contains("AdminMenu#hiddenAction");
        assertThat(response)
                .doesNotContain("SECRET_AUTOCOMPLETE_XYZ");
    }
}
