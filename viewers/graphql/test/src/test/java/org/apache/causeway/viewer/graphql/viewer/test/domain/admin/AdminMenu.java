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
package org.apache.causeway.viewer.graphql.viewer.test.domain.admin;

import java.util.List;

import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.apache.causeway.applib.annotation.Action;
import org.apache.causeway.applib.annotation.ActionLayout;
import org.apache.causeway.applib.annotation.DomainService;
import org.apache.causeway.applib.annotation.PriorityPrecedence;
import org.apache.causeway.applib.annotation.SemanticsOf;
import org.apache.causeway.applib.annotation.Where;
import org.apache.causeway.commons.internal.base._Strings;
import org.apache.causeway.viewer.graphql.viewer.test.domain.dept.DeptHead;
import org.apache.causeway.viewer.graphql.viewer.test.domain.dept.DeptHeadRepository;

import lombok.RequiredArgsConstructor;

@Named("university.admin.AdminMenu")
@DomainService
@Priority(PriorityPrecedence.EARLY)
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class AdminMenu {

    @Action(semantics = SemanticsOf.NON_IDEMPOTENT)
    @ActionLayout(hidden = Where.EVERYWHERE)
    public void adminAction() {
    }

    @Action(semantics = SemanticsOf.NON_IDEMPOTENT)
    public void otherAdminAction() {
    }
    public String disableOtherAdminAction() {
        return "yup, disabled!";
    }

    @Action(semantics = SemanticsOf.NON_IDEMPOTENT)
    public void actionWithDisabledParam(final String firstParam, final String secondParam, final String thirdParameter) {
    }
    public String disable0ActionWithDisabledParam() {
        return "yup, disabled!";
    }
    public String disable2ActionWithDisabledParam(final String firstParam, final String secondParam) {
        return _Strings.isNullOrEmpty(secondParam) ? null : "Disabled because secondParam is not empty";
    }

    @Action(semantics = SemanticsOf.NON_IDEMPOTENT)
    public void actionWithHiddenParam(final String firstParam, final String secondParam) {
    }
    public boolean hide0ActionWithHiddenParam() {
        return true;
    }

    // hidden action used to exercise the rich-schema choices/default/autoComplete resolvers of
    // action parameters of hidden actions
    final DeptHeadRepository deptHeadRepository;

    @Action(semantics = SemanticsOf.IDEMPOTENT)
    public void hiddenSecretAction(final String secretParam, final DeptHead secretHead) {
    }
    public boolean hideHiddenSecretAction() {
        return true;
    }

    public List<String> choices0HiddenSecretAction(final String secretParam) {
        return List.of("SECRET_CHOICE_XYZ");
    }

    public String default0HiddenSecretAction(final String secretParam) {
        return "SECRET_DEFAULT_XYZ";
    }

    public List<DeptHead> autoComplete1HiddenSecretAction(final String secretParam, final DeptHead secretHead, final String search) {
        return deptHeadRepository.findByNameContaining(search);
    }

}
