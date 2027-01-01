/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.use.item;

import ac.rook.core.replay.scene.action.ActionPackets;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.definition.Definitions;
import ac.rook.protocol.registry.holder.Holder;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.music.InstrumentComponent;
import ac.rook.protocol.world.item.instrument.Instrument;
import ac.rook.protocol.world.item.instrument.InstrumentDefinition;
import ac.rook.protocol.world.sound.SoundSource;
import org.jspecify.annotations.Nullable;

// InstrumentItem.play
record HornSound(RecordedWorld world, ActionPackets packets) {

    private static final float RANGE_PER_VOLUME = 16.0F;

    void play(ItemStack item) {
        InstrumentComponent component = item.get(DataComponentType.INSTRUMENT);
        if (component == null) {
            return;
        }
        InstrumentDefinition instrument = definition(component.instrument());
        if (instrument != null) {
            packets.onEntity(
                    world.player().id(),
                    SoundSource.RECORDS,
                    instrument.sound(),
                    instrument.range() / RANGE_PER_VOLUME);
        }
    }

    private @Nullable InstrumentDefinition definition(Holder<Instrument, InstrumentDefinition> instrument) {
        Instrument entry = instrument.entry();
        return entry != null
                ? world.data().registry(Registries.INSTRUMENT).definition(entry, Definitions.INSTRUMENT)
                : instrument.definition();
    }
}
