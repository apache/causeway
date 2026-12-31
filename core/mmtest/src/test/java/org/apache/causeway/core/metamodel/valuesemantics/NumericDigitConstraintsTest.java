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
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NumericDigitConstraintsTest {

    private final ObjectFeature feature = mock(ObjectFeature.class);
    private Context context;
    private MetaModelContext_forTesting metamodel;

    @BeforeEach
    void setUp() {
        var id = mock(Identifier.class);
        var interaction = mock(InteractionContext.class);
        when(interaction.getLocale()).thenReturn(UserLocale.valueOf(Locale.UK));
        context = new Context(id, interaction);
        var loader = mock(SpecificationLoader.class);
        when(loader.loadFeature(id)).thenReturn(Optional.of(feature));
        metamodel = MetaModelContext_forTesting.builder().specificationLoader(loader).build();
    }

    private <F extends Facet> F install(Class<F> type) {
        var facet = mock(type);
        when(feature.lookupFacet(type)).thenReturn(Optional.of(facet));
        return facet;
    }

    static Stream<NumericValueSemanticsAbstract<?>> binaryFloatingPoint() {
        return Stream.of(new FloatValueSemantics(), new DoubleValueSemantics());
    }

    static Stream<NumericValueSemanticsAbstract<?>> decimals() {
        return Stream.concat(binaryFloatingPoint(), Stream.of(new BigDecimalValueSemantics()));
    }

    static Stream<NumericValueSemanticsAbstract<?>> integers() {
        return Stream.of(new ByteValueSemantics(), new ShortValueSemantics(),
                new IntValueSemantics(), new LongValueSemantics(), new BigIntegerValueSemantics());
    }

    static Stream<NumericValueSemanticsAbstract<?>> numbers() {
        return Stream.concat(integers(), decimals());
    }

    private <T> void configure(NumericValueSemanticsAbstract<T> semantics) {
        if (semantics instanceof BigDecimalValueSemantics decimal) {
            decimal.setCausewayConfiguration(metamodel.getConfiguration());
        }
    }

    @ParameterizedTest
    @MethodSource("numbers")
    <T> void integerLimits(NumericValueSemanticsAbstract<T> semantics) {
        configure(semantics);
        var one = semantics.parseTextRepresentation(context, "1");
        var hundred = semantics.parseTextRepresentation(context, "100");
        when(install(MinIntegerDigitsFacet.class).minIntegerDigits()).thenReturn(2);
        when(install(MaxIntegerDigitsFacet.class).maxIntegerDigits()).thenReturn(2);
        assertThat(semantics.titlePresentation(context, one)).isEqualTo("01");
        assertThat(semantics.titlePresentation(context, hundred)).isEqualTo("100");
        assertThat(semantics.parseTextRepresentation(context, "12")).isNotNull();
        assertThatThrownBy(() -> semantics.parseTextRepresentation(context, "1"))
                .isInstanceOf(TextEntryParseException.class).hasMessageContaining("minimum of 2");
        assertThatThrownBy(() -> semantics.parseTextRepresentation(context, "100"))
                .isInstanceOf(TextEntryParseException.class).hasMessageContaining("No more than 2");
    }

    @ParameterizedTest
    @MethodSource("decimals")
    <T> void fractionalDisplay(NumericValueSemanticsAbstract<T> semantics) {
        configure(semantics);
        var value = semantics.parseTextRepresentation(context, "1.236");
        when(install(MinFractionalDigitsFacet.class).minFractionalDigits()).thenReturn(2);
        when(install(MaxFractionalDigitsFacet.class).maxFractionalDigits()).thenReturn(2);
        assertThat(semantics.titlePresentation(context, value)).isEqualTo("1.24");
        assertThat(semantics.titlePresentation(context, semantics.parseTextRepresentation(context, "1.2")))
                .isEqualTo("1.20");
    }

    @ParameterizedTest
    @MethodSource("integers")
    void totalDigits(NumericValueSemanticsAbstract<?> semantics) {
        when(install(MaxTotalDigitsFacet.class).maxTotalDigits()).thenReturn(2);
        assertThat(semantics.parseTextRepresentation(context, "99")).isNotNull();
        assertThatThrownBy(() -> semantics.parseTextRepresentation(context, "100"))
                .isInstanceOf(TextEntryParseException.class).hasMessageContaining("digits can be entered in total");
    }

    // CAUSEWAY-4036: characterise current parsing. ValueSemantics documents
    // exemptions for Float and Double that the shared parser does not apply.
    @ParameterizedTest
    @MethodSource("decimals")
    void fractionalInputLimit(NumericValueSemanticsAbstract<?> semantics) {
        when(install(MaxFractionalDigitsFacet.class).maxFractionalDigits()).thenReturn(2);
        assertThat(semantics.parseTextRepresentation(context, "1.12")).isNotNull();
        assertThatThrownBy(() -> semantics.parseTextRepresentation(context, "1.125"))
                .isInstanceOf(TextEntryParseException.class).hasMessageContaining("after the decimal separator");
    }

    @ParameterizedTest
    @MethodSource("decimals")
    void totalInputLimitIncludesFraction(NumericValueSemanticsAbstract<?> semantics) {
        when(install(MaxTotalDigitsFacet.class).maxTotalDigits()).thenReturn(3);
        assertThat(semantics.parseTextRepresentation(context, "1.25")).isNotNull();
        assertThatThrownBy(() -> semantics.parseTextRepresentation(context, "12.25"))
                .isInstanceOf(TextEntryParseException.class).hasMessageContaining("digits can be entered in total");
    }
}
