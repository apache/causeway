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
package org.apache.causeway.regressiontests.core.wrapperfactory.integtests;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.apache.causeway.applib.services.wrapper.HiddenException;
import org.apache.causeway.applib.services.wrapper.WrapperFactory;
import org.apache.causeway.applib.services.wrapper.control.SyncControl;
import org.apache.causeway.core.runtime.wrap.WrappingObject;
import org.apache.causeway.testdomain.wrapperfactory.VisibilityDemo;
import org.apache.causeway.testdomain.wrapperfactory.VisibilityDemoRepository;
import org.apache.causeway.testdomain.wrapperfactory.VisibilityDemo_bumpUsingMixin;

/**
 * Tests that the {@link WrapperFactory} invoke path enforces object-level visibility:
 * any interaction on a hidden object is rejected fail-closed, unless rules are skipped.
 *
 * @see org.apache.causeway.core.runtimeservices.wrapper.handlers.DomainObjectInvocationHandler
 */
class WrapperFactory_visibility_IntegTest extends CoreWrapperFactory_IntegTestAbstract {

    @Inject WrapperFactory wrapperFactory;
    @Inject VisibilityDemoRepository visibilityDemoRepository;

    // -- HELPERS

    VisibilityDemo newVisibilityDemo(final String name) {
        return VisibilityDemo.builder()
                .name(name)
                .build();
    }

    // -- TESTS

    @Test
    void hiddenEntity_anyInteraction_rejectedWithHiddenException() {
        runWithNewTransaction(() -> {
            var entity = visibilityDemoRepository.persist(newVisibilityDemo("fred"));
            entity.markHidden();

            var wrapper = wrapperFactory.wrap(entity);

            assertThatThrownBy(wrapper::title).isInstanceOf(HiddenException.class);
            assertThatThrownBy(wrapper::getNum).isInstanceOf(HiddenException.class);
            assertThatThrownBy(() -> wrapper.setNum(1L)).isInstanceOf(HiddenException.class);
            assertThatThrownBy(wrapper::increment).isInstanceOf(HiddenException.class);
            assertThatThrownBy(() -> ((WrappingObject) wrapper).__causeway_save()).isInstanceOf(HiddenException.class);
        });
    }

    @Test
    void visibleEntity_anyInteraction_allowed() {
        runWithNewTransaction(() -> {
            var entity = visibilityDemoRepository.persist(newVisibilityDemo("fred"));

            var wrapper = wrapperFactory.wrap(entity);

            assertThat(wrapper.getNum()).isNull();
            assertThat(wrapper.title()).isEqualTo("fred");
            assertThat(wrapper.increment().getNum()).isEqualTo(1L);
            wrapper.setNum(2L);
            assertThat(wrapper.getNum()).isEqualTo(2L);
        });
    }

    @Test
    void transientEntity_wrap_failsAssertively() {
        runWithNewTransaction(() -> {
            var entity = newVisibilityDemo("fred");

            assertThatThrownBy(() -> wrapperFactory.wrap(entity)).isInstanceOf(AssertionError.class);
        });
    }

    @Test
    void hiddenEntity_skipRules_notVetoed() {
        runWithNewTransaction(() -> {
            var entity = visibilityDemoRepository.persist(newVisibilityDemo("fred"));
            entity.markHidden();

            var wrapper = wrapperFactory.wrap(entity, SyncControl.defaults().withSkipRules());

            assertThat(wrapper.getNum()).isNull();
            assertThat(wrapper.title()).isEqualTo("fred");
        });
    }

    @Test
    void visibleEntity_mixin_allowed() {
        runWithNewTransaction(() -> {
            var entity = visibilityDemoRepository.persist(newVisibilityDemo("fred"));

            var mixin = wrapperFactory.wrapMixinT(VisibilityDemo_bumpUsingMixin.class, entity);

            assertThat(mixin.act().getNum()).isEqualTo(1L);
        });
    }

    @Test
    void hiddenEntity_mixin_rejectedWithHiddenException() {
        runWithNewTransaction(() -> {
            var entity = visibilityDemoRepository.persist(newVisibilityDemo("fred"));
            entity.markHidden();

            var mixin = wrapperFactory.wrapMixinT(VisibilityDemo_bumpUsingMixin.class, entity);

            assertThatThrownBy(mixin::act).isInstanceOf(HiddenException.class);
        });
    }

}