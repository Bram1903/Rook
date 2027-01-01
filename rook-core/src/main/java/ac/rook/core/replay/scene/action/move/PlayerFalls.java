/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.move;

import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.action.ActionPackets;
import ac.rook.core.replay.scene.action.Sounds;
import ac.rook.core.replay.scene.action.block.RecordedBlocks;
import ac.rook.core.replay.world.entity.move.EntityPosition;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.world.sound.SoundEvent;

import java.util.function.Consumer;

// LivingEntity.causeFallDamage
public final class PlayerFalls implements Consumer<PlayerMove> {

    private static final SoundEvent SMALL = Sounds.named("entity.player.small_fall");
    private static final SoundEvent BIG = Sounds.named("entity.player.big_fall");
    private static final double SAFE_DISTANCE = 3.0;
    private static final int MAX_SMALL_DAMAGE = 4;
    private static final float VOLUME = 0.5F;
    private static final float PITCH = 0.75F;
    private static final double SOUND_BELOW = 0.2; // LivingEntity.playBlockFallSound

    private final SceneContext context;
    private final RecordedBlocks blocks;
    private final ActionPackets packets;
    private double fallen;
    private double lastFall;

    public PlayerFalls(SceneContext context, RecordedBlocks blocks, ActionPackets packets) {
        this.context = context;
        this.blocks = blocks;
        this.packets = packets;
    }

    @Override
    public void accept(PlayerMove move) {
        fallen += move.fallen();
        if (move.onGround()) {
            lastFall = fallen;
            fallen = 0.0;
        }
    }

    // once the server sent that a fall hurt
    public void hurt(EntityPosition player) {
        packets.atPlayer(Math.floor(lastFall - SAFE_DISTANCE) > MAX_SMALL_DAMAGE ? BIG : SMALL, 1.0F, 1.0F);
        blocks.at(BlockPosition.containing(player.x(), player.y() - SOUND_BELOW, player.z()))
                .filter(block -> !block.isAir())
                .flatMap(context.blockSounds()::of)
                .ifPresent(group -> packets.atPlayer(group.fall(), group.volume() * VOLUME, group.pitch() * PITCH));
    }
}
