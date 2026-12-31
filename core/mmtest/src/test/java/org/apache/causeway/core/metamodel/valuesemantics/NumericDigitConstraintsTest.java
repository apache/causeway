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
package org.apache.causeway.core.metamodel.valuesemantics;

import java.util.Locale;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import org.apache.causeway.applib.Identifier;
import org.apache.causeway.applib.exceptions.recoverable.TextEntryParseException;
import org.apache.causeway.applib.locale.UserLocale;
import org.apache.causeway.applib.services.iactn.InteractionContext;
import org.apache.causeway.applib.value.semantics.ValueSemanticsProvider.Context;
import org.apache.causeway.core.metamodel.facetapi.Facet;
import org.apache.causeway.core.metamodel.facets.objectvalue.digits.MaxFractionalDigitsFacet;
import org.apache.causeway.core.metamodel.facets.objectvalue.digits.MaxIntegerDigitsFacet;
import org.apache.causeway.core.metamodel.facets.objectvalue.digits.MaxTotalDigitsFacet;
import org.apache.causeway.core.metamodel.facets.objectvalue.digits.MinFractionalDigitsFacet;
import org.apache.causeway.core.metamodel.facets.objectvalue.digits.MinIntegerDigitsFacet;
import org.apache.causeway.core.metamodel.spec.feature.ObjectFeature;
import org.apache.causeway.core.metamodel.specloader.SpecificationLoader;
import org.apache.causeway.core.mmtestsupport.MetaModelContext_forTesting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NumericDigitConstraintsTest {

    enum NumericType {
        BYTE, SHORT, INT, LONG, BIG_INTEGER, FLOAT, DOUBLE, BIG_DECIMAL
    }

    private final ObjectFeature feature = mock(ObjectFeature.class);
    private Context context;
    private Context unconstrained;
    private MetaModelContext_forTesting metamodel;

    @BeforeEach
    void setUp() {
        var id = mock(Identifier.class);
        var interaction = mock(InteractionContext.class);
        when(interaction.getLocale()).thenReturn(UserLocale.valueOf(Locale.UK));
        context = new Context(id, interaction);
        unconstrained = new Context(null, interaction);
        var loader = mock(SpecificationLoader.class);
        when(loader.loadFeature(id)).thenReturn(Optional.of(feature));
        metamodel = MetaModelContext_forTesting.builder().specificationLoader(loader).build();
    }

    private NumericValueSemanticsAbstract<?> semanticsFor(NumericType type) {
        return switch (type) {
            case BYTE -> new ByteValueSemantics();
            case SHORT -> new ShortValueSemantics();
            case INT -> new IntValueSemantics();
            case LONG -> new LongValueSemantics();
            case BIG_INTEGER -> new BigIntegerValueSemantics();
            case FLOAT -> new FloatValueSemantics();
            case DOUBLE -> new DoubleValueSemantics();
            case BIG_DECIMAL -> {
                var decimal = new BigDecimalValueSemantics();
                decimal.setCausewayConfiguration(metamodel.getConfiguration());
                yield decimal;
            }
        };
    }

    private <F extends Facet> F install(Class<F> type) {
        var facet = mock(type);
        when(feature.lookupFacet(type)).thenReturn(Optional.of(facet));
        return facet;
    }

    private <T> String render(NumericValueSemanticsAbstract<T> semantics, String text) {
        // Existing values can exceed the input limits of the feature being rendered.
        var value = semantics.parseTextRepresentation(unconstrained, text);
        return semantics.titlePresentation(context, value);
    }

    @ParameterizedTest
    @EnumSource
    void integerLimits(NumericType type) {
        // given
        var semantics = semanticsFor(type);
        when(install(MinIntegerDigitsFacet.class).minIntegerDigits()).thenReturn(2);
        when(install(MaxIntegerDigitsFacet.class).maxIntegerDigits()).thenReturn(2);

        // when
        var padded = render(semantics, "1");
        var untruncated = render(semantics, "100");
        var accepted = semantics.parseTextRepresentation(context, "12");
        var tooShort = catchThrowable(() -> semantics.parseTextRepresentation(context, "1"));
        var tooLong = catchThrowable(() -> semantics.parseTextRepresentation(context, "100"));

        // then
        assertThat(padded).isEqualTo("01");
        assertThat(untruncated).isEqualTo("100");
        assertThat(accepted).isNotNull();
        assertThat(tooShort).isInstanceOf(TextEntryParseException.class).hasMessageContaining("minimum of 2");
        assertThat(tooLong).isInstanceOf(TextEntryParseException.class).hasMessageContaining("No more than 2");
    }

    @ParameterizedTest
    @EnumSource(names = {"FLOAT", "DOUBLE", "BIG_DECIMAL"})
    void fractionalDisplay(NumericType type) {
        // given
        var semantics = semanticsFor(type);
        when(install(MinFractionalDigitsFacet.class).minFractionalDigits()).thenReturn(2);
        when(install(MaxFractionalDigitsFacet.class).maxFractionalDigits()).thenReturn(2);

        // when
        var rounded = render(semantics, "1.236");
        var padded = render(semantics, "1.2");

        // then
        assertThat(rounded).isEqualTo("1.24");
        assertThat(padded).isEqualTo("1.20");
    }

    @ParameterizedTest
    @EnumSource(names = {"BYTE", "SHORT", "INT", "LONG", "BIG_INTEGER"})
    void totalDigits(NumericType type) {
        // given
        var semantics = semanticsFor(type);
        when(install(MaxTotalDigitsFacet.class).maxTotalDigits()).thenReturn(2);

        // when
        var accepted = semantics.parseTextRepresentation(context, "99");
        var rejected = catchThrowable(() -> semantics.parseTextRepresentation(context, "100"));

        // then
        assertThat(accepted).isNotNull();
        assertThat(rejected).isInstanceOf(TextEntryParseException.class)
                .hasMessageContaining("digits can be entered in total");
    }

    @ParameterizedTest
    @EnumSource(names = {"FLOAT", "DOUBLE", "BIG_DECIMAL"})
    void fractionalInputLimit(NumericType type) {
        // given
        var semantics = semanticsFor(type);
        when(install(MaxFractionalDigitsFacet.class).maxFractionalDigits()).thenReturn(2);

        // when
        var accepted = semantics.parseTextRepresentation(context, "1.12");
        var rejected = catchThrowable(() -> semantics.parseTextRepresentation(context, "1.125"));

        // then
        assertThat(accepted).isNotNull();
        assertThat(rejected).isInstanceOf(TextEntryParseException.class)
                .hasMessageContaining("after the decimal separator");
    }

    @ParameterizedTest
    @EnumSource(names = {"FLOAT", "DOUBLE", "BIG_DECIMAL"})
    void totalInputLimitIncludesFraction(NumericType type) {
        // given
        var semantics = semanticsFor(type);
        when(install(MaxTotalDigitsFacet.class).maxTotalDigits()).thenReturn(3);

        // when
        var accepted = semantics.parseTextRepresentation(context, "1.25");
        var rejected = catchThrowable(() -> semantics.parseTextRepresentation(context, "12.25"));

        // then
        assertThat(accepted).isNotNull();
        assertThat(rejected).isInstanceOf(TextEntryParseException.class)
                .hasMessageContaining("digits can be entered in total");
    }
}
