/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.section;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.level.biome.Biome;
import ac.rook.protocol.world.level.chunk.ChunkSection;
import ac.rook.protocol.world.level.chunk.PalettedContainer;
import ac.rook.protocol.world.level.chunk.container.MutableContainer;
import ac.rook.protocol.world.level.chunk.container.PlaceListener;
import ac.rook.protocol.world.level.chunk.container.value.ValueIds;

public final class MutableSection implements ChunkSection, PlaceListener {

    private final SectionFormat format;
    private final MutableContainer<BlockState> states;
    private final MutableContainer<Biome> biomes;
    private final Runnable changed;
    private int nonEmptyBlockCount;
    private int fluidCount;

    private MutableSection(
            SectionFormat format,
            MutableContainer<BlockState> states,
            MutableContainer<Biome> biomes,
            Runnable changed) {
        this.format = format;
        this.states = states;
        this.biomes = biomes;
        this.changed = changed;

        states.listener(this);
        biomes.listener((oldId, newId) -> changed.run());
    }

    public static MutableSection copyOf(SectionView view, Runnable changed) {
        SectionFormat format = view.format();
        MutableSection copy = new MutableSection(
                format,
                MutableContainer.copyOf(view.blockStates(), format.statesPacker(), format.stateIds()),
                MutableContainer.copyOf(view.biomes(), format.biomesPacker(), format.biomeIds()),
                changed);
        copy.nonEmptyBlockCount = view.nonEmptyBlockCount();
        copy.fluidCount = view.fluidCount();
        return copy;
    }

    public static MutableSection empty(SectionFormat format, Runnable changed) {
        ValueIds<BlockState> states = format.stateIds();
        ValueIds<Biome> biomes = format.biomeIds();
        return new MutableSection(
                format,
                MutableContainer.filled(format.statesPacker(), states, states.idOf(states.fallback())),
                MutableContainer.filled(format.biomesPacker(), biomes, Math.max(biomes.idOf(biomes.fallback()), 0)),
                changed);
    }

    // a block goes by its state and a biome by its entry, since an id means another thing in another release
    public MutableSection in(SectionFormat target) {
        MutableSection written = empty(target, () -> {});
        written.states.copyFrom(states);
        written.biomes.copyFrom(biomes);
        if (format.fluidCount() && target.fluidCount()) {
            written.fluidCount = fluidCount;
        }
        return written;
    }

    public int encode(Buffer buffer, int index) {
        int at = index;
        buffer.putShort(at, nonEmptyBlockCount);
        at += Short.BYTES;
        if (format.fluidCount()) {
            buffer.putShort(at, fluidCount);
            at += Short.BYTES;
        }
        return biomes.encode(buffer, states.encode(buffer, at));
    }

    @Override
    public void changed(int oldId, int newId) {
        if (isAir(oldId) != isAir(newId)) {
            nonEmptyBlockCount += isAir(oldId) ? 1 : -1;
        }
        if (format.fluidCount() && hasFluid(oldId) != hasFluid(newId)) {
            fluidCount += hasFluid(oldId) ? -1 : 1;
        }
        changed.run();
    }

    private boolean isAir(int id) {
        BlockState state = format.stateIds().byId(id);
        return state == null || state.isAir();
    }

    private boolean hasFluid(int id) {
        return format.stateIds().byId(id) instanceof BlockState state && state.hasFluid();
    }

    @Override
    public int nonEmptyBlockCount() {
        return nonEmptyBlockCount;
    }

    @Override
    public int fluidCount() {
        return fluidCount;
    }

    @Override
    public PalettedContainer<BlockState> blockStates() {
        return states;
    }

    @Override
    public PalettedContainer<Biome> biomes() {
        return biomes;
    }
}
