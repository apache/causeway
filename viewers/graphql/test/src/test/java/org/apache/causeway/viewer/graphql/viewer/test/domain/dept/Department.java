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
package org.apache.causeway.viewer.graphql.viewer.test.domain.dept;

import jakarta.inject.Inject;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import org.apache.causeway.applib.annotation.Action;
import org.apache.causeway.applib.annotation.ActionLayout;
import org.apache.causeway.applib.annotation.Bounding;
import org.apache.causeway.applib.annotation.Collection;
import org.apache.causeway.applib.annotation.CollectionLayout;
import org.apache.causeway.applib.annotation.DomainObject;
import org.apache.causeway.applib.annotation.DomainObjectLayout;
import org.apache.causeway.applib.annotation.Editing;
import org.apache.causeway.applib.annotation.Nature;
import org.apache.causeway.applib.annotation.Optionality;
import org.apache.causeway.applib.annotation.Parameter;
import org.apache.causeway.applib.annotation.ParameterLayout;
import org.apache.causeway.applib.annotation.Property;
import org.apache.causeway.applib.annotation.SemanticsOf;
import org.apache.causeway.applib.layout.component.CssClassFaPosition;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Entity
@Table(
        schema = "public",
        name = "Department"
)
@jakarta.inject.Named("university.dept.Department")
@NoArgsConstructor
@DomainObject(nature = Nature.ENTITY, bounding = Bounding.BOUNDED)
@DomainObjectLayout(describedAs = "University department specializing in a field of study")
public class Department implements Comparable<Department> {

    public Department(String name, DeptHead deptHead) {
        this.name = name;
        this.deptHead = deptHead;
    }

    @Id
    @GeneratedValue
    private Long id;

    @Getter @Setter
    private String name;
    @Action(semantics = SemanticsOf.IDEMPOTENT)
    @ActionLayout(
            named = "Rename department",
            describedAs = "Changes the department display name",
            cssClassFa = "pen-to-square",
            cssClassFaPosition = CssClassFaPosition.RIGHT)
    public class changeName {

        public Department act(
                @Parameter(
                        maxLength = 50,
                        regexPattern = "[A-Za-z !]+",
                        regexPatternFlags = java.util.regex.Pattern.CASE_INSENSITIVE)
                @ParameterLayout(
                        named = "Replacement name",
                        describedAs = "New name for the department",
                        multiLine = 2,
                        typicalLength = 30)
                final String newName){

            setName(newName);
            return Department.this;
        }

        public String default0Act(){
            return getName();
        }

        public String validate0Act(String name) {
            if (name.contains("!")) {
                return "Name cannot contain '!' character";
            }
            return null;
        }
    }

    @Getter @Setter
    @Property(editing = Editing.ENABLED) // yes, I know: this duplicates the functionality of changeDeptHead action
    @OneToOne(optional = true)
    @JoinColumn(name = "deptHead_id")
    private DeptHead deptHead;

    // overriding the default via @DomainObject to filter out the current dept head.
    public List<DeptHead> autoCompleteDeptHead(String search) {
        return deptHeadRepository.findByNameContaining(search)
                .stream()
                .filter(x -> x != getDeptHead())
                .collect(Collectors.toList());
    }

    @Action(semantics = SemanticsOf.IDEMPOTENT)
    @ActionLayout(associateWith = "deptHead")
    public class changeDeptHead {
        public Department act(DeptHead newDeptHead) {
            setDeptHead(newDeptHead);
            return Department.this;
        }
        public DeptHead default0Act() {
            return getDeptHead();
        }
        public String validate0Act(DeptHead newDeptHead) {
            if (newDeptHead == getDeptHead()) {
                return "Same as current";
            }
            return null;
        }
    }

    @OneToMany(mappedBy = "department")
    private Set<StaffMember> staffMembers = new TreeSet<>();

    private static final AtomicInteger INSTRUMENTED_MATERIALIZATION_COUNT = new AtomicInteger();

    // Presentation paging remains independent from the bounded GraphQL transport window.
    @Collection
    @CollectionLayout(
            named = "Department staff",
            describedAs = "Staff assigned to this department",
            paged = 5)
    public List<StaffMember> getStaffMembers() {
        return staffMembers.stream().sorted().collect(Collectors.toList());
    }

    @Collection
    @CollectionLayout(sortedBy = StaffMemberByNameDescending.class)
    public List<StaffMember> getConfiguredStaffMembers() {
        return new ArrayList<>(staffMembers);
    }

    public static class StaffMemberByNameDescending implements Comparator<StaffMember> {
        @Override
        public int compare(final StaffMember left, final StaffMember right) {
            return Comparator.comparing(StaffMember::getName).reversed().compare(left, right);
        }
    }

    @Collection
    public List<StaffMember> getInstrumentedStaffMembers() {
        var result = new ArrayList<StaffMember>();
        staffMembers.forEach(staffMember -> {
            INSTRUMENTED_MATERIALIZATION_COUNT.incrementAndGet();
            result.add(staffMember);
        });
        return result;
    }

    public static void resetInstrumentedMaterializationCount() {
        INSTRUMENTED_MATERIALIZATION_COUNT.set(0);
    }

    public static int instrumentedMaterializationCount() {
        return INSTRUMENTED_MATERIALIZATION_COUNT.get();
    }

    @Collection
    public List<StaffMember> getHiddenStaffMembers() {
        return new ArrayList<>(staffMembers);
    }

    public boolean hideHiddenStaffMembers() {
        return true;
    }

    // hidden member used to exercise the rich-schema choices/autoComplete resolvers of hidden properties
    @Property
    @Transient
    public DeptHead getHiddenHead() {
        return deptHead;
    }

    public boolean hideHiddenHead() {
        return true;
    }

    public List<DeptHead> choicesHiddenHead() {
        return deptHeadRepository.findAll();
    }

    public List<DeptHead> autoCompleteHiddenHead(final String search) {
        return deptHeadRepository.findByNameContaining(search);
    }

    @Collection
    public List<StaffMember> getDisabledStaffMembers() {
        return staffMembers.stream().sorted().collect(Collectors.toList());
    }

    public String disableDisabledStaffMembers() {
        return "Collection interactions are disabled";
    }

    @Action(semantics = SemanticsOf.IDEMPOTENT)
    @ActionLayout(associateWith = "staffMembers")
    public class addStaffMember {

        public Department act(StaffMember staffMember) {
            var department = Department.this;

            department.staffMembers.add(staffMember);
            staffMember.setDepartment(department);
            return department;
        }
    }

    @Action(semantics = SemanticsOf.IDEMPOTENT)
    @ActionLayout(associateWith = "staffMembers")
    public class addStaffMembers {

        public Department act(List<StaffMember> staffMembers) {
            var department = Department.this;

            staffMembers.forEach(sm -> sm.setDepartment(department));
            department.staffMembers.addAll(staffMembers);

            return department;
        }
        public List<StaffMember> choices0Act() {
            var choices = new ArrayList<>(staffMemberRepository.findAll());
            choices.removeAll(getStaffMembers());
            return choices;
        }

        @Inject StaffMemberRepository staffMemberRepository;
    }

    @Collection
    public List<Person> getPeople() {
        var people = new ArrayList<Person>();
        if (deptHead != null) {
            people.add(deptHead);
        }
        people.addAll(staffMembers);
        people.sort(Comparator.comparing(Person::getName));
        return people;
    }

    @Action(semantics = SemanticsOf.SAFE)
    @ActionLayout(associateWith = "people")
    public class inspectPeople {

        public String act(
                @Parameter(optionality = Optionality.OPTIONAL)
                final List<Person> people) {
            return people.stream()
                    .map(Person::getName)
                    .sorted()
                    .collect(Collectors.joining(", "));
        }

        public List<Person> choices0Act() {
            return getPeople();
        }

        public String validate0Act(final List<Person> people) {
            return people == null || people.isEmpty()
                    ? "Select at least one person"
                    : null;
        }

        public String validateAct(final List<Person> people) {
            return validate0Act(people);
        }
    }

    @Action(semantics = SemanticsOf.IDEMPOTENT)
    @ActionLayout(associateWith = "staffMembers")
    @RequiredArgsConstructor
    public class removeStaffMember {

        public Department act(StaffMember staffMember) {
            var department = Department.this;

            department.getStaffMembers().add(staffMember);
            staffMember.setDepartment(department);
            return department;
        }
        public List<StaffMember> choices0Act() {
            var department = Department.this;
            return department.getStaffMembers()
                        .stream()
                        .sorted(Comparator.comparing(StaffMember::getName))
                        .collect(Collectors.toList());
        }
    }

    @Override
    public int compareTo(final Department o) {
        return Comparator.comparing(Department::getName).compare(this, o);
    }

    @Inject @Transient private DeptHeadRepository deptHeadRepository;

}
