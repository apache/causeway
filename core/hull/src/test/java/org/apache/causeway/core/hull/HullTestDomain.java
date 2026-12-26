package org.apache.causeway.core.hull;

import java.util.ArrayList;
import java.util.List;

import org.apache.causeway.applib.annotation.Action;
import org.apache.causeway.applib.annotation.DomainObject;
import org.apache.causeway.applib.annotation.Editing;
import org.apache.causeway.applib.annotation.Property;
import org.apache.causeway.applib.annotation.PropertyLayout;
import org.apache.causeway.applib.annotation.SemanticsOf;
import org.apache.causeway.applib.annotation.Where;

/**
 * A small, persistence-free domain object for the hull {@link MemberAccess} tests.
 *
 * <p>
 *     Mirrors the member variety of the Wicket e2e {@code Archive} fixture - an editable
 *     property, a read-only property, members hidden imperatively and via annotation, a
 *     collection, and an action - but without JPA, so the hull tests need no database.
 * </p>
 */
@DomainObject
public class HullTestDomain {

    @Property(editing = Editing.ENABLED)
    private String label = "initial-label";

    @Property
    private String content;

    private final List<HullTestEntry> entries = new ArrayList<>();

    @Property
    public String getSecretNote() {
        return "CONFIDENTIAL_MEMBER_VALUE";
    }

    /**
     * Hides {@link #getSecretNote()} imperatively (CAUSEWAY-4050 convention).
     */
    public boolean hideSecretNote() {
        return true;
    }

    @Property
    @PropertyLayout(hidden = Where.EVERYWHERE)
    public String getInternalCode() {
        return "INTERNAL_CODE_VALUE";
    }

    @Action(semantics = SemanticsOf.IDEMPOTENT)
    public String ping() {
        return "pong";
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(final String label) {
        this.label = label;
    }

    /**
     * Read-only: no setter, so a write is vetoed (usability).
     */
    public String getContent() {
        return content;
    }

    public List<HullTestEntry> getEntries() {
        return entries;
    }

    public void addEntry(final HullTestEntry entry) {
        this.entries.add(entry);
    }
}