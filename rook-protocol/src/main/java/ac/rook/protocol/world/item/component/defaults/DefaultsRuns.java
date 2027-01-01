/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.defaults;

import ac.rook.protocol.data.file.ByteReader;
import ac.rook.protocol.data.run.RunReader;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

public final class DefaultsRuns {
    private final DefaultComponents pool;
    private final byte[] runs;
    private volatile @Nullable ItemDefaults filled;

    public DefaultsRuns(DefaultComponents pool, byte[] runs) {
        this.pool = pool;
        this.runs = runs;
    }

    public ItemDefaults filled() {
        ItemDefaults result = filled;
        if (result == null) {
            result = new ItemDefaults(
                    pool, new RunReader(new ByteReader(runs, "the default component runs")).read(pool.listCount()));
            filled = result;
        }
        return result;
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof DefaultsRuns runsOf && Arrays.equals(runs, runsOf.runs);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(runs);
    }
}
