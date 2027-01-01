/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.tag;

import ac.rook.protocol.data.Table;

public final class Tag {
    private final String name;
    private final Table registry;
    private final int[] members;
    private final long[] entryBits;

    public Tag(String name, Table registry, int[] members) {
        this.name = name;
        this.registry = registry;
        this.members = members;
        this.entryBits = new long[(registry.size() + Long.SIZE - 1) / Long.SIZE];

        for (int member : members) {
            entryBits[member / Long.SIZE] |= 1L << member;
        }
    }

    public String name() {
        return name;
    }

    public Table registry() {
        return registry;
    }

    public int size() {
        return members.length;
    }

    public int member(int index) {
        return members[index];
    }

    public boolean contains(int entry) {
        return entry >= 0 && entry < registry.size() && (entryBits[entry / Long.SIZE] & 1L << entry) != 0;
    }

    @Override
    public String toString() {
        return registry + "#" + name;
    }
}
