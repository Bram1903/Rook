/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.data.pool.block;

import ac.rook.protocol.data.file.ByteReader;
import ac.rook.protocol.data.run.RunReader;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.level.material.Fluid;
import ac.rook.protocol.world.level.material.FluidFlag;
import ac.rook.protocol.world.level.material.FluidState;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public final class FluidSection {

    public @Nullable FluidState[][] read(ByteReader reader, String[] names) {
        Map<String, Fluid> types = new HashMap<>();
        FluidState[] states = new FluidState[reader.readCount()];
        for (int state = 0; state < states.length; state++) {
            String name = names[reader.readReference(names.length)];
            int flags = reader.readByte();
            if ((flags & ~FluidFlag.ALL) != 0) {
                throw reader.malformed("gives the fluid state " + state + " the unknown flags " + flags);
            }
            int amount = reader.readVarInt();
            if (amount < 0) {
                throw reader.malformed("gives the fluid state " + state + " the amount " + amount);
            }
            states[state] = new FluidState(
                    types.computeIfAbsent(name, type -> new Fluid(Identifier.parse(type))),
                    FluidFlag.EMPTY.in(flags),
                    FluidFlag.SOURCE.in(flags),
                    amount,
                    FluidFlag.FALLING.in(flags),
                    reader.readFloat(),
                    reader.readFloat());
        }
        RunReader runs = new RunReader(reader);
        @Nullable FluidState[][] lists = new FluidState[reader.readCount()][];
        for (int list = 0; list < lists.length; list++) {
            int[] references = runs.read(states.length);
            lists[list] = new FluidState[references.length];
            for (int place = 0; place < references.length; place++) {
                lists[list][place] = references[place] < 0 ? null : states[references[place]];
            }
        }
        return lists;
    }
}
