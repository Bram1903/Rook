/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands.target.block;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.attack.cast.SentPoint;
import ac.rook.core.player.client.tick.order.PickTargets;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.world.block.BlockHitResult;
import org.jspecify.annotations.Nullable;

public final class TargetPoint implements TickEndCheck, PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Target", "Point", "Targeted two points at once")
            .alertAt(1, 5)
            .banAt(50)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    private long block = PickTargets.NO_BLOCK;
    private @Nullable Direction face;
    private @Nullable BlockHitResult placed;
    private int entityId = PickTargets.NO_ENTITY;
    private double x;
    private double y;
    private double z;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.INTERACT, Play.Serverbound.PLAYER_ACTION, Play.Serverbound.USE_ITEM_ON);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        if (packet instanceof Interact interact) {
            checkEntity(player, interact);
        } else {
            checkBlock(player, packet);
        }
    }

    // Minecraft.startUseItem gives both hands the one pick
    private void checkEntity(RookPlayer player, Interact interact) {
        if (interact.position() == null) {
            return;
        }
        if (interact.entityId() == entityId && differs(interact)) {
            flagAndMitigate(player, MitigationLadder.INTERACT, "two positions on entity " + entityId);
        }
        entityId = interact.entityId();
        x = interact.x();
        y = interact.y();
        z = interact.z();
    }

    private boolean differs(Interact interact) {
        double rounding = SentPoint.rounding(interact);
        return Math.abs(interact.x() - x) > rounding
                || Math.abs(interact.y() - y) > rounding
                || Math.abs(interact.z() - z) > rounding;
    }

    private void checkBlock(RookPlayer player, ServerboundPacket packet) {
        long target = PickTargets.block(packet);
        if (target == PickTargets.NO_BLOCK) {
            return;
        }
        Direction side = packet instanceof UseItemOn use ? use.direction() : ((PlayerAction) packet).direction();
        BlockHitResult hit = packet instanceof UseItemOn use ? use.hitResult() : null;
        if (target == block && (side != face || hit != null && placed != null && !hit.equals(placed))) {
            String details = side != face ? face + " and " + side : "two positions on " + side;
            flagAndMitigate(player, MitigationLadder.of(packet), details);
        }
        block = target;
        face = side;
        placed = hit != null ? hit : placed;
    }

    @Override
    public void tickEnd(RookPlayer player) {
        block = PickTargets.NO_BLOCK;
        face = null;
        placed = null;
        entityId = PickTargets.NO_ENTITY;
    }
}
