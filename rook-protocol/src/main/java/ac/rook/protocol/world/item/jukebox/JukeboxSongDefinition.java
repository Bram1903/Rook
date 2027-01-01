/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.jukebox;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.world.sound.SoundEvent;

public record JukeboxSongDefinition(SoundEvent sound, Text description, float lengthInSeconds, int comparatorOutput) {}
