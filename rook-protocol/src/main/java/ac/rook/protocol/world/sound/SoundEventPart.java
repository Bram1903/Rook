/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.sound;

import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.definition.DefinitionContext;
import ac.rook.protocol.registry.definition.DefinitionParts;
import org.jspecify.annotations.Nullable;

// a sound in place keeps only its identifier here, since a definition holds no range
public final class SoundEventPart {
    private final DefinitionParts parts;

    public SoundEventPart(DefinitionParts parts) {
        this.parts = parts;
    }

    public @Nullable SoundEvent read(@Nullable Tag tag, DefinitionContext context) {
        if (tag instanceof CompoundTag direct) {
            Identifier sound = parts.identifier(direct, "sound_id");
            return sound == null ? null : SoundEvent.of(sound);
        }
        Identifier name = parts.identifier(tag);
        return name == null ? null : context.entry(name);
    }
}
