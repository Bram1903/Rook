/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.move;

import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.action.ActionPackets;
import ac.rook.core.replay.scene.action.block.RecordedBlocks;
import ac.rook.core.replay.scene.action.block.StandingBlock;
import ac.rook.core.replay.scene.update.ScenePart;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.core.replay.world.entity.move.EntityPosition;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.player.PlayerInput;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.tag.TagKey;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockTags;
import ac.rook.protocol.world.block.BlockType;

import java.util.Optional;
import java.util.function.Consumer;

// Entity.applyMovementEmissionAndPlaySound
public final class PlayerSteps implements ScenePart, Consumer<PlayerMove> {

    private static final float STEPS_PER_BLOCK = 0.6F;
    private static final float VOLUME = 0.15F;
    private static final float MUFFLED_VOLUME = 0.05F;
    private static final float MUFFLED_PITCH = 0.8F;

    private final SceneContext context;
    private final RecordedWorld world;
    private final RecordedBlocks blocks;
    private final ActionPackets packets;
    private final StandingBlock standing;
    private final AmethystChime chime;
    private float distance;
    private float nextStep = 1.0F;
    private boolean sneaking;

    public PlayerSteps(SceneContext context, RecordedWorld world, RecordedBlocks blocks, ActionPackets packets) {
        this.context = context;
        this.world = world;
        this.blocks = blocks;
        this.packets = packets;
        this.standing = new StandingBlock(blocks);
        this.chime = new AmethystChime(packets);
    }

    @Override
    public void onPacket(RecordedPacket packet) {
        if (packet.type().equals(Play.Serverbound.CLIENT_TICK_END)) {
            chime.tick();
        } else if (packet.type().equals(Play.Serverbound.PLAYER_INPUT)
                && context.decode(packet, world) instanceof PlayerInput input) {
            sneaking = input.input().shift();
        }
    }

    @Override
    public void accept(PlayerMove move) {
        if (move.onGround() && sneaking) {
            return;
        }
        BlockPosition standsOn = standing.under(move.to());
        Optional<BlockState> stands = blocks.at(standsOn).filter(block -> !block.isAir());
        boolean climbs = stands.filter(block -> is(block, BlockTags.CLIMBABLE)).isPresent();
        distance += (float) ((climbs ? move.distance() : move.horizontalDistance()) * STEPS_PER_BLOCK);
        if (distance > nextStep && stands.isPresent() && (move.onGround() || climbs)) {
            BlockPosition under = standing.soundBlock(move.to(), standsOn);
            blocks.at(under).filter(block -> !block.isAir()).ifPresent(block -> step(move.to(), under, block));
            nextStep = (int) distance + 1;
        }
    }

    private void step(EntityPosition player, BlockPosition under, BlockState block) {
        BlockPosition feet = BlockPosition.containing(player.x(), player.y(), player.z());
        if (blocks.at(feet).filter(at -> !at.fluidState().isEmpty()).isPresent()) {
            muffled(block);
            return;
        }
        BlockState above = blocks.at(under.above()).orElse(block);
        if (is(above, BlockTags.COMBINATION_STEP_SOUND_BLOCKS)) {
            plain(above);
            muffled(block);
        } else if (is(above, BlockTags.INSIDE_STEP_SOUND_BLOCKS)) {
            plain(above);
        } else {
            plain(block);
        }
        if (is(block, BlockTags.CRYSTAL_SOUND_BLOCKS)) {
            chime.play();
        }
    }

    private void plain(BlockState block) {
        context.blockSounds()
                .of(block)
                .ifPresent(group -> packets.atPlayer(group.step(), group.volume() * VOLUME, group.pitch()));
    }

    private void muffled(BlockState block) {
        context.blockSounds()
                .of(block)
                .ifPresent(group ->
                        packets.atPlayer(group.step(), group.volume() * MUFFLED_VOLUME, group.pitch() * MUFFLED_PITCH));
    }

    private boolean is(BlockState block, TagKey<BlockType> tag) {
        return world.data().registry(Registries.BLOCK).tag(tag).contains(block.type());
    }
}
