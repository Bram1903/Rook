/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.dig;

import ac.rook.core.replay.scene.action.ActionPackets;
import ac.rook.core.replay.scene.action.PlayerActions;
import ac.rook.core.replay.scene.action.block.RecordedBlocks;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.play.clientbound.world.effect.LevelEvent;
import ac.rook.protocol.world.block.BlockState;

import java.util.HashMap;
import java.util.Map;

// a block breaks once the server took it away
final class BrokenBlocks {

    private static final int MAX_WAITING = 256;

    private final RecordedWorld world;
    private final RecordedBlocks blocks;
    private final ActionPackets packets;
    private final Map<BlockPosition, Waiting> waiting = new HashMap<>();
    private int ticks;

    BrokenBlocks(RecordedWorld world, RecordedBlocks blocks, ActionPackets packets) {
        this.world = world;
        this.blocks = blocks;
        this.packets = packets;
    }

    void expect(BlockPosition position, BlockState block) {
        if (waiting.size() < MAX_WAITING) {
            waiting.put(position, new Waiting(block, ticks));
        }
    }

    void expect(BlockPosition position) {
        blocks.at(position).ifPresent(block -> expect(position, block));
    }

    void tick() {
        ticks++;
        waiting.values().removeIf(block -> ticks - block.since() > PlayerActions.MAX_WAIT_TICKS);
    }

    void update() {
        waiting.entrySet().removeIf(entry -> {
            BlockState block = entry.getValue().block();
            boolean removed = blocks.at(entry.getKey())
                    .filter(now -> !now.type().equals(block.type()))
                    .isPresent();
            if (removed) {
                packets.event(
                        LevelEvent.Type.PARTICLES_AND_SOUND_DESTROY_BLOCK,
                        entry.getKey(),
                        world.data().blockStates().idOf(block));
            }
            return removed;
        });
    }

    private record Waiting(BlockState block, int since) {}
}
