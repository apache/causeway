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

import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import org.apache.causeway.applib.annotation.DomainObject;
import org.apache.causeway.applib.annotation.DomainObjectLayout;
import org.apache.causeway.applib.annotation.Editing;
import org.apache.causeway.applib.annotation.LabelPosition;
import org.apache.causeway.applib.annotation.Nature;
import org.apache.causeway.applib.annotation.Navigable;
import org.apache.causeway.applib.annotation.Optionality;
import org.apache.causeway.applib.annotation.Property;
import org.apache.causeway.applib.annotation.PropertyLayout;
import org.apache.causeway.applib.annotation.Where;
import org.apache.causeway.applib.value.Blob;
import org.apache.causeway.applib.value.Clob;
import org.apache.causeway.persistence.jpa.applib.types.BlobJpaEmbeddable;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        schema = "public",
        name = "StaffMember"
)
@jakarta.inject.Named("university.dept.StaffMember")
@DomainObject(nature = Nature.ENTITY, autoCompleteRepository = StaffMemberRepository.class, autoCompleteMethod = "findByNameMatching")
@DomainObjectLayout(describedAs = "Staff member of a university department, responsible for delivering lectures, tutorials, exam invigilation and candidate interviews")
@NoArgsConstructor
public class StaffMember extends Person implements Comparable<StaffMember> {

    public StaffMember(
            final String name,
            final Department department,
            final Grade grade) {
        this.name = name;
        this.department = department;
        this.grade = grade;
    }

    @Id
    @GeneratedValue
    private Long id;

    @Getter @Setter
    @Property(
            editing = Editing.ENABLED,
            maxLength = 40,
            regexPattern = "[A-Za-z .!'-]+",
            regexPatternFlags = java.util.regex.Pattern.CASE_INSENSITIVE)
    @PropertyLayout(
            named = "Staff display name",
            describedAs = "Name shown for the staff member",
            multiLine = 2,
            labelPosition = LabelPosition.TOP,
            typicalLength = 24)
    private String name;
    public String validateName(final String proposedName) {
        if(proposedName.contains("!")) {
            return "Name cannot contain '!' character";
        }
        return null;
    }

    private static final AtomicInteger DEPARTMENT_READ_COUNT = new AtomicInteger();

    @ManyToOne(optional = false)
    @JoinColumn(name = "department_id")
    @Setter
    private Department department;

    @Property
    @PropertyLayout(navigable = Navigable.PARENT)
    public Department getDepartment() {
        DEPARTMENT_READ_COUNT.incrementAndGet();
        return department;
    }

    public static void resetDepartmentReadCount() {
        DEPARTMENT_READ_COUNT.set(0);
    }

    public static int departmentReadCount() {
        return DEPARTMENT_READ_COUNT.get();
    }

    @Getter @Setter
    @Property(editing = Editing.ENABLED)
    private Grade grade;

    @AttributeOverrides({
            @AttributeOverride(name="name",    column=@Column(name="photo_name")),
            @AttributeOverride(name="mimeType",column=@Column(name="photo_mimeType")),
            @AttributeOverride(name="bytes",   column=@Column(name="photo_bytes"))
    })
    @Embedded
    private BlobJpaEmbeddable photo;

    @Property(
            optionality = Optionality.OPTIONAL,
            editing = Editing.ENABLED,
            fileAccept = "application/pdf")
    @PropertyLayout(fieldSetId = "content", sequence = "1")
    public Blob getPhoto() {
        return BlobJpaEmbeddable.toBlob(photo);
    }
    public void setPhoto(final Blob photo) {
        this.photo = BlobJpaEmbeddable.fromBlob(photo);
    }

    @Transient
    @Setter
    private Clob profile;

    @Property(editing = Editing.ENABLED, fileAccept = "text/plain")
    @PropertyLayout(fieldSetId = "content", sequence = "2")
    public Clob getProfile() {
        return profile != null
                ? profile
                : new Clob("profile.txt", "text/plain", "Profile for " + name);
    }

    @Property
    public String getWindowProbe() {
        if ("Window Error".equals(name)) {
            throw new IllegalStateException("Window probe unavailable");
        }
        return name;
    }

    /**
     * A regular (non-LOB) property hidden imperatively via {@code hideXxx()}.
     * Used to verify that the simple schema's property read resolver honours
     * the framework's {@code isVisible()} consent (CAUSEWAY-4050).
     */
    @Property
    public String getHiddenName() {
        return "CONFIDENTIAL_MEMBER_NAME";
    }

    public boolean hideHiddenName() {
        return true;
    }

    /**
     * A property that is hidden imperatively via {@code hideXxx()}, and that additionally
     * offers choices (automatic, from the enum type) and an explicit autoComplete support
     * method. Used to verify that the rich-schema choices/autoComplete resolvers honour
     * the framework's {@code isVisible()} consent (CWE-863).
     */
    @Property
    public Grade getHiddenGrade() {
        return Grade.PROFESSOR;
    }

    public boolean hideHiddenGrade() {
        return true;
    }

    public List<Grade> choicesHiddenGrade() {
        return List.of(Grade.PROFESSOR, Grade.LECTURER);
    }

    public List<Grade> autoCompleteHiddenGrade(final String search) {
        return List.of(Grade.PROFESSOR);
    }

    @Property
    @PropertyLayout(hidden = Where.EVERYWHERE)
    public Blob getHiddenPhoto() {
        return new Blob(
                "hidden.pdf",
                "application/pdf",
                "CONFIDENTIAL_RESOURCE_CONTENT".getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public int compareTo(final StaffMember o) {
        return Comparator.comparing(StaffMember::getName).compare(this, o);
    }
}
