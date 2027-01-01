/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.use.block.sound;

import ac.rook.core.replay.scene.action.ActionPackets;
import ac.rook.core.replay.scene.action.block.BlockSounds;
import ac.rook.core.replay.scene.action.use.block.change.BlockChange;

// BlockItem.place, which Paper moved to the block that was clicked
public final class PlaceSounds implements BlockChangeSound {

    private static final float PITCH = 0.8F;

    private final BlockSounds sounds;
    private final ActionPackets packets;

    public PlaceSounds(BlockSounds sounds, ActionPackets packets) {
        this.sounds = sounds;
        this.packets = packets;
    }

    @Override
    public boolean play(BlockChange change) {
        if (change.use().item().isEmpty()
                || change.after().isAir()
                || !change.before().isReplaceable()) {
            return false;
        }
        sounds.of(change.after())
                .ifPresent(group -> packets.at(
                        change.use().clicked(), group.place(), (group.volume() + 1.0F) / 2.0F, group.pitch() * PITCH));
        return true;
    }
}
