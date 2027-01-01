/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.dig;

import ac.rook.core.player.action.block.dig.progress.speed.MiningSpeed;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.action.ActionPackets;
import ac.rook.core.replay.scene.action.block.RecordedBlocks;
import ac.rook.core.replay.scene.action.move.PlayerMove;
import ac.rook.core.replay.scene.update.ScenePart;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.ClientboundPlayerAbilities;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import org.jspecify.annotations.Nullable;

import java.util.Set;
import java.util.function.Consumer;

// ServerPlayerGameMode.handleBlockBreakAction and tick
public final class PlayerDigs implements ScenePart, Consumer<PlayerMove> {

    private static final Set<PacketType<?>> TYPES =
            Set.of(Play.Serverbound.PLAYER_ACTION, Play.Serverbound.CLIENT_TICK_END, Play.Clientbound.PLAYER_ABILITIES);
    private static final int CRACK_STEPS = 10;

    private final SceneContext context;
    private final RecordedWorld world;
    private final RecordedBlocks blocks;
    private final ActionPackets packets;
    private final RecordedModifiers modifiers;
    private final MiningSpeed speed;
    private final BrokenBlocks broken;
    private final BlockHalves halves;
    private @Nullable RecordedDig dig;
    private boolean breaksInstantly;

    public PlayerDigs(SceneContext context, RecordedWorld world, RecordedBlocks blocks, ActionPackets packets) {
        this.context = context;
        this.world = world;
        this.blocks = blocks;
        this.packets = packets;
        this.modifiers = new RecordedModifiers(context, world, blocks);
        this.speed = new MiningSpeed(context.recording().release().protocol());
        this.broken = new BrokenBlocks(world, blocks, packets);
        this.halves = new BlockHalves(blocks);
        this.breaksInstantly = world.level()
                .spawnInfo()
                .filter(spawn -> GameMode.CREATIVE.equals(spawn.gameMode()))
                .isPresent();
    }

    @Override
    public void onPacket(RecordedPacket packet) {
        if (packet.type().equals(Play.Serverbound.CLIENT_TICK_END)) {
            tick();
        } else if (TYPES.contains(packet.type())) {
            onPacket(context.decode(packet, world));
        }
    }

    @Override
    public void update() {
        broken.update();
    }

    @Override
    public void accept(PlayerMove move) {
        modifiers.onGround(move.onGround());
    }

    private void onPacket(Packet packet) {
        if (packet instanceof ClientboundPlayerAbilities abilities) {
            breaksInstantly = abilities.instabuild();
        } else if (packet instanceof PlayerAction action) {
            if (PlayerAction.Action.START_DESTROY_BLOCK.equals(action.action())) {
                blocks.at(action.position())
                        .filter(block -> !block.isAir())
                        .ifPresent(block -> start(action.position(), block));
            } else if (PlayerAction.Action.STOP_DESTROY_BLOCK.equals(action.action())) {
                stop(action.position());
            } else if (PlayerAction.Action.ABORT_DESTROY_BLOCK.equals(action.action())) {
                dig = null;
                packets.cracks(action.position(), ActionPackets.NO_CRACKS);
            }
        }
    }

    private void start(BlockPosition position, BlockState block) {
        dig = null;
        if (breaksInstantly || progress(block) >= 1.0F) {
            expect(position, block);
            return;
        }
        dig = new RecordedDig(position, block);
        show(dig);
    }

    private void stop(BlockPosition position) {
        if (dig != null && dig.position().equals(position)) {
            packets.cracks(position, ActionPackets.NO_CRACKS);
            expect(position, dig.block());
            dig = null;
        }
    }

    private void expect(BlockPosition position, BlockState block) {
        broken.expect(position, block);
        if (breaksInstantly) {
            halves.other(position, block).ifPresent(broken::expect);
        }
    }

    private void tick() {
        broken.tick();
        if (dig != null) {
            dig.tick();
            show(dig);
        }
    }

    private void show(RecordedDig current) {
        int cracks = (int) (progress(current.block()) * (current.ticks() + 1) * CRACK_STEPS);
        if (current.show(cracks)) {
            packets.cracks(current.position(), cracks);
        }
    }

    private float progress(BlockState block) {
        return speed.progress(world.data(), world.player().inventory().mainHand(), block, modifiers);
    }
}
