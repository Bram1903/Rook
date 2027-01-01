/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.version;

import java.util.Comparator;
import java.util.regex.Pattern;

record Version(int major, int minor, int patch, boolean snapshot) implements RookVersion {

    static final Pattern FORMAT = Pattern.compile("(\\d+)\\.(\\d+)\\.(\\d+)(-SNAPSHOT)?");

    private static final Comparator<RookVersion> ORDER = Comparator.comparingInt(RookVersion::major)
            .thenComparingInt(RookVersion::minor)
            .thenComparingInt(RookVersion::patch)
            .thenComparing(RookVersion::snapshot, Comparator.reverseOrder());

    @Override
    public boolean isAtLeast(RookVersion other) {
        return compareTo(other) >= 0;
    }

    @Override
    public int compareTo(RookVersion other) {
        return ORDER.compare(this, other);
    }

    @Override
    public String toString() {
        return major + "." + minor + "." + patch + (snapshot ? "-SNAPSHOT" : "");
    }
}
