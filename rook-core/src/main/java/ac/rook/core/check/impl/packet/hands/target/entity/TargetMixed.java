/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands.target.entity;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.PickTargets;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.type.PacketTypes;

public final class TargetMixed implements TickEndCheck, PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Target", "Mixed", "Targeted an entity and a block at once")
            .alertAt(1, 5)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    private int entityId = PickTargets.NO_ENTITY;
    private boolean blockTargeted;
    private boolean ignoredEntity;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(
                Play.Serverbound.ATTACK,
                Play.Serverbound.INTERACT,
                Play.Serverbound.PLAYER_ACTION,
                Play.Serverbound.USE_ITEM_ON);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        int entity = PickTargets.entityId(packet);
        if (entity != PickTargets.NO_ENTITY) {
            entityId = entity;
            if (blockTargeted && !mayTargetBoth(player)) {
                flagAndMitigate(player, MitigationLadder.of(packet), "targeted an entity after a block");
            }
        } else if (PickTargets.block(packet) != PickTargets.NO_BLOCK) {
            boolean ignored =
                    packet instanceof UseItemOn && player.blockHits().newest().ignoredEntity();
            ignoredEntity = ignored && (ignoredEntity || !blockTargeted);
            blockTargeted = true;
            if (entityId != PickTargets.NO_ENTITY && !mayTargetBoth(player)) {
                flagAndMitigate(player, MitigationLadder.of(packet), "targeted a block after an entity");
            }
        }
    }

    private boolean mayTargetBoth(RookPlayer player) {
        return ignoredEntity
                && player.pickRules().mayIgnore(entityId, player.ticks().count() + 1);
    }

    @Override
    public void tickEnd(RookPlayer player) {
        entityId = PickTargets.NO_ENTITY;
        blockTargeted = false;
    }
}
