/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.instrument;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.definition.DefinitionContext;
import ac.rook.protocol.registry.definition.DefinitionParts;
import ac.rook.protocol.registry.definition.read.DefinitionReader;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.sound.SoundEvent;
import ac.rook.protocol.world.sound.SoundEventPart;
import org.jspecify.annotations.Nullable;

// the damage a horn takes is sent from 26.3, and vanilla reads it as 0 where it is left out
public final class InstrumentReader implements DefinitionReader<InstrumentDefinition> {
    private static final String DURABILITY_DAMAGE = "durability_damage";

    private final DefinitionParts parts;
    private final SoundEventPart sounds;

    public InstrumentReader(DefinitionParts parts) {
        this.parts = parts;
        this.sounds = new SoundEventPart(parts);
    }

    @Override
    public @Nullable InstrumentDefinition read(Tag data, DefinitionContext context) {
        if (!(data instanceof CompoundTag compound)) {
            return null;
        }
        SoundEvent sound = sounds.read(compound.get("sound_event"), context);
        Float useDuration = parts.floatNumber(compound, "use_duration");
        Float range = parts.floatNumber(compound, "range");
        Text description = parts.text(compound, "description");
        Integer damage = context.protocol().isAtLeast(Release.V26_3) && compound.contains(DURABILITY_DAMAGE)
                ? parts.integer(compound, DURABILITY_DAMAGE)
                : Integer.valueOf(0);
        if (sound == null || useDuration == null || range == null || description == null || damage == null) {
            return null;
        }
        return new InstrumentDefinition(sound, useDuration, range, damage, description);
    }
}
