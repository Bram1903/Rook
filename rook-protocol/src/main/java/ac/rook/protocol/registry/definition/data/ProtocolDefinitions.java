/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.definition.data;

import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.release.Protocol;
import org.jspecify.annotations.Nullable;

import java.util.Map;

public final class ProtocolDefinitions {
    private final PooledDefinitions pool;
    private final Protocol protocol;
    private final Map<String, int[]> byTable;

    public ProtocolDefinitions(PooledDefinitions pool, Protocol protocol, Map<String, int[]> byTable) {
        this.pool = pool;
        this.protocol = protocol;
        this.byTable = Map.copyOf(byTable);
    }

    public @Nullable Tag tag(String table, int id) {
        int[] definitions = byTable.get(table);
        if (definitions == null || id < 0 || id >= definitions.length || definitions[id] < 0) {
            return null;
        }
        return pool.tag(definitions[id], protocol);
    }
}
