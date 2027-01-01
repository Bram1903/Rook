/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.data.protocol;

import ac.rook.protocol.data.ProtocolTable;
import ac.rook.protocol.data.Table;
import ac.rook.protocol.data.file.ByteReader;
import ac.rook.protocol.data.run.RunReader;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

public final class TableRuns {
    private final Table table;
    private final byte[] runs;
    private volatile @Nullable ProtocolTable filled;

    public TableRuns(Table table, byte[] runs) {
        this.table = table;
        this.runs = runs;
    }

    public ProtocolTable filled() {
        ProtocolTable result = filled;
        if (result == null) {
            synchronized (this) {
                result = filled;
                if (result == null) {
                    result = fill();
                    filled = result;
                }
            }
        }
        return result;
    }

    private ProtocolTable fill() {
        int[] entryById = new RunReader(new ByteReader(runs, "the runs of " + table)).read(table.size());
        int[] idByEntry = new int[table.size()];
        Arrays.fill(idByEntry, -1);
        for (int id = 0; id < entryById.length; id++) {
            if (entryById[id] >= 0) {
                idByEntry[entryById[id]] = id;
            }
        }
        return new ProtocolTable(table, entryById, idByEntry);
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof TableRuns runsOf && table == runsOf.table && Arrays.equals(runs, runsOf.runs);
    }

    @Override
    public int hashCode() {
        return 31 * table.number() + Arrays.hashCode(runs);
    }
}
