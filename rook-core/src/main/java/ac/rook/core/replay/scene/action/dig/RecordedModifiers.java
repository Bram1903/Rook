/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.dig;

import ac.rook.core.player.action.block.dig.progress.speed.MiningModifiers;
import ac.rook.core.player.replica.status.effects.Effects;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.action.PacketCache;
import ac.rook.core.replay.scene.action.block.RecordedBlocks;
import ac.rook.core.replay.scene.player.RecordedPlayer;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.core.replay.world.packet.PacketKey;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateAttributes;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateMobEffect;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.world.effect.MobEffect;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.level.material.Fluid;
import lombok.Getter;
import lombok.Setter;

import java.util.Objects;
import java.util.Optional;

final class RecordedModifiers implements MiningModifiers {

    private final RecordedWorld world;
    private final RecordedBlocks blocks;
    private final PacketCache<Packet> packets;

    @Getter
    @Setter
    private boolean onGround = true;

    RecordedModifiers(SceneContext context, RecordedWorld world, RecordedBlocks blocks) {
        this.world = world;
        this.blocks = blocks;
        this.packets = new PacketCache<>(context, world, packet -> packet);
    }

    @Override
    public double efficiency() {
        return attribute(Attribute.MINING_EFFICIENCY, 0.0);
    }

    @Override
    public int haste() {
        return Math.max(amplifier(MobEffect.HASTE), amplifier(MobEffect.CONDUIT_POWER));
    }

    @Override
    public int fatigue() {
        return amplifier(MobEffect.MINING_FATIGUE);
    }

    @Override
    public double breakSpeed() {
        return attribute(Attribute.BLOCK_BREAK_SPEED, 1.0);
    }

    @Override
    public double underwaterSpeed() {
        return eyeInWater() ? attribute(Attribute.SUBMERGED_MINING_SPEED, 0.2) : 1.0;
    }

    private boolean eyeInWater() {
        return world.playerPosition()
                .map(player -> BlockPosition.containing(player.x(), player.y() + RecordedPlayer.EYE_HEIGHT, player.z()))
                .flatMap(blocks::at)
                .filter(block -> block.fluidState().type().equals(Fluid.WATER))
                .isPresent();
    }

    private double attribute(Attribute attribute, double other) {
        return last(Play.Clientbound.UPDATE_ATTRIBUTES, attribute)
                .filter(UpdateAttributes.class::isInstance)
                .flatMap(packet -> ((UpdateAttributes) packet)
                        .attributes().stream()
                                .filter(snapshot -> snapshot.attribute().equals(attribute))
                                .map(world.data().attributeRanges()::value)
                                .filter(Objects::nonNull)
                                .findFirst())
                .orElse(other);
    }

    private int amplifier(MobEffect effect) {
        return last(Play.Clientbound.UPDATE_MOB_EFFECT, effect)
                .map(packet -> ((UpdateMobEffect) packet).amplifier())
                .orElse(Effects.ABSENT);
    }

    private Optional<Packet> last(PacketType<?> type, Object subject) {
        return world.playerEntity()
                .flatMap(player -> player.packets().get(new PacketKey(type, subject)))
                .map(packets::at);
    }
}
