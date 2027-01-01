/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.platform.build;

import java.util.Comparator;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record BuildVersion(int major, int minor, int commits) implements Comparable<BuildVersion> {

    private static final Pattern FORMAT = Pattern.compile("(\\d{1,9})\\.(\\d{1,9})\\.(\\d{1,9})");
    private static final Comparator<BuildVersion> ORDER = Comparator.comparingInt(BuildVersion::major)
            .thenComparingInt(BuildVersion::minor)
            .thenComparingInt(BuildVersion::commits);

    public static Optional<BuildVersion> of(String version) {
        Matcher parts = FORMAT.matcher(version);
        if (!parts.matches()) {
            return Optional.empty();
        }
        return Optional.of(new BuildVersion(
                Integer.parseInt(parts.group(1)), Integer.parseInt(parts.group(2)), Integer.parseInt(parts.group(3))));
    }

    @Override
    public int compareTo(BuildVersion other) {
        return ORDER.compare(this, other);
    }

    @Override
    public String toString() {
        return major + "." + minor + "." + commits;
    }
}
