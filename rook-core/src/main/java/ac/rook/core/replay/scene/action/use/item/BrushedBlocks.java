/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.use.item;

import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.action.ActionPackets;
import ac.rook.core.replay.scene.action.Sounds;
import ac.rook.core.replay.scene.action.block.RecordedBlocks;
import ac.rook.core.replay.scene.update.ScenePart;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.world.block.BlockState;
import org.jspecify.annotations.Nullable;

// BrushItem.onUseTick
public final class BrushedBlocks implements ScenePart {

    private static final int TICKS_BETWEEN = 10;
    private static final int FIRST_TICK = 5;

    private final SceneContext context;
    private final RecordedWorld world;
    private final RecordedBlocks blocks;
    private final ActionPackets packets;
    private @Nullable BlockPosition brushed;
    private int ticks;

    public BrushedBlocks(SceneContext context, RecordedWorld world, RecordedBlocks blocks, ActionPackets packets) {
        this.context = context;
        this.world = world;
        this.blocks = blocks;
        this.packets = packets;
    }

    @Override
    public void onPacket(RecordedPacket packet) {
        if (packet.type().equals(Play.Serverbound.CLIENT_TICK_END)) {
            tick();
        } else if (packet.type().equals(Play.Serverbound.USE_ITEM_ON)
                || packet.type().equals(Play.Serverbound.PLAYER_ACTION)) {
            onPacket(context.decode(packet, world));
        }
    }

    private void onPacket(Packet packet) {
        if (packet instanceof UseItemOn use) {
            brushed = brushes() ? use.hitResult().position() : null;
            ticks = 0;
        } else if (packet instanceof PlayerAction action
                && PlayerAction.Action.RELEASE_USE_ITEM.equals(action.action())) {
            brushed = null;
        }
    }

    private void tick() {
        if (brushed == null) {
            return;
        }
        if (!brushes()) {
            brushed = null;
        } else if (++ticks % TICKS_BETWEEN == FIRST_TICK) {
            BlockPosition block = brushed;
            blocks.at(block)
                    .ifPresent(
                            state -> packets.at(block, Sounds.named("item.brush.brushing." + kind(state)), 1.0F, 1.0F));
        }
    }

    private boolean brushes() {
        return world.player().inventory().mainHand().type().identifier().path().equals("brush");
    }

    private static String kind(BlockState block) {
        return switch (block.type().identifier().path()) {
            case "suspicious_sand" -> "sand";
            case "suspicious_gravel" -> "gravel";
            default -> "generic";
        };
    }
}
