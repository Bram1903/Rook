/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.release;

import java.util.List;

public final class Release implements Comparable<Release> {
    public static final Release V1_21_4 = new Release("1.21.4", 769);
    public static final Release V1_21_5 = new Release("1.21.5", 770);
    public static final Release V1_21_6 = new Release("1.21.6", 771);
    public static final Release V1_21_7 = new Release("1.21.7", 772);
    public static final Release V1_21_8 = new Release("1.21.8", 772);
    public static final Release V1_21_9 = new Release("1.21.9", 773);
    public static final Release V1_21_10 = new Release("1.21.10", 773);
    public static final Release V1_21_11 = new Release("1.21.11", 774);
    public static final Release V26_1 = new Release("26.1", 775);
    public static final Release V26_1_1 = new Release("26.1.1", 775);
    public static final Release V26_1_2 = new Release("26.1.2", 775);
    public static final Release V26_2 = new Release("26.2", 776);
    public static final Release V26_3 = new Release("26.3", 777);
    public static final Release V26_4 = new Release("26.4", 778);
    public static final Release V26_4_1 = new Release("26.4.1", 779);

    private static final List<Release> ALL = List.of(
            V1_21_4, V1_21_5, V1_21_6, V1_21_7, V1_21_8, V1_21_9, V1_21_10, V1_21_11, V26_1, V26_1_1, V26_1_2, V26_2,
            V26_3, V26_4, V26_4_1);

    private final String name;
    private final int protocolNumber;
    private final int[] version;

    private Release(String name, int protocolNumber) {
        String[] parts = name.split("\\.", -1);

        this.name = name;
        this.protocolNumber = protocolNumber;
        this.version = new int[parts.length];

        for (int index = 0; index < parts.length; index++) {
            version[index] = Integer.parseInt(parts[index]);
        }
    }

    public static List<Release> all() {
        return ALL;
    }

    public String name() {
        return name;
    }

    public Protocol protocol() {
        return Protocol.of(protocolNumber);
    }

    int protocolNumber() {
        return protocolNumber;
    }

    public boolean isAtLeast(Release release) {
        return compareTo(release) >= 0;
    }

    public boolean isBefore(Release release) {
        return compareTo(release) < 0;
    }

    @Override
    public int compareTo(Release other) {
        if (protocolNumber != other.protocolNumber) {
            return Integer.compare(protocolNumber, other.protocolNumber);
        }
        int shared = Math.min(version.length, other.version.length);
        for (int index = 0; index < shared; index++) {
            if (version[index] != other.version[index]) {
                return Integer.compare(version[index], other.version[index]);
            }
        }
        return Integer.compare(version.length, other.version.length);
    }

    @Override
    public String toString() {
        return name;
    }
}
