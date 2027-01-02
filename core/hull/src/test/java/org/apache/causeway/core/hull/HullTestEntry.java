package org.apache.causeway.core.hull;

import org.apache.causeway.applib.annotation.DomainObject;
import org.apache.causeway.applib.annotation.Property;

/**
 * A collection element for {@link HullTestDomain}, giving the hull tests a collection
 * member to pin.  The {@link #hidden()} method provides object-level hiding (CAUSEWAY-4050
 * convention; special-cased, not discovered as an action), so a hidden entry is excluded
 * from a USER-initiated collection read but not from a framework-initiated one.
 */
@DomainObject
public class HullTestEntry {

    @Property
    private final String title;

    private final boolean hiddenEntry;

    public HullTestEntry(final String title, final boolean hiddenEntry) {
        this.title = title;
        this.hiddenEntry = hiddenEntry;
    }

    public String getTitle() {
        return title;
    }

    public boolean hidden() {
        return hiddenEntry;
    }
}