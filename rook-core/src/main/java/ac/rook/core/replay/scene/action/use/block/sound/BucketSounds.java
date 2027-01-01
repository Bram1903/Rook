/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.use.block.sound;

import ac.rook.core.replay.scene.action.ActionPackets;
import ac.rook.core.replay.scene.action.Sounds;
import ac.rook.core.replay.scene.action.use.block.change.BlockChange;
import ac.rook.protocol.world.sound.SoundSource;

import java.util.Map;

// BucketItem.playEmptySound and MobBucketItem.playEmptySound
public final class BucketSounds implements BlockChangeSound {

    private static final String BUCKET = "_bucket";
    private static final Map<String, String> BY_ITEM = Map.of(
            "water_bucket", "empty",
            "lava_bucket", "empty_lava",
            "cod_bucket", "empty_fish",
            "salmon_bucket", "empty_fish",
            "pufferfish_bucket", "empty_fish",
            "tropical_fish_bucket", "empty_fish",
            "axolotl_bucket", "empty_axolotl",
            "tadpole_bucket", "empty_tadpole");

    private final ActionPackets packets;

    public BucketSounds(ActionPackets packets) {
        this.packets = packets;
    }

    @Override
    public boolean play(BlockChange change) {
        // everybody gets the sound of a cauldron, the player too
        if (change.nameBefore().endsWith("cauldron")) {
            return true;
        }
        String sound = BY_ITEM.get(change.itemName());
        if (sound == null) {
            return false;
        }
        boolean mob = !sound.equals("empty") && !sound.equals("empty_lava");
        packets.at(
                change.position().center(),
                mob ? SoundSource.NEUTRAL : SoundSource.BLOCKS,
                Sounds.named("item.bucket." + sound),
                1.0F,
                1.0F);
        return true;
    }
}
