/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands.interact;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.PacketGroups;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class InteractOrder implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Interact", "Order", "Interacted in the wrong order")
            .alertAt(1, 5)
            .banAt(10)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    private boolean pointSent;
    private int pointEntityId;
    private @Nullable InteractionHand pointHand;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketGroups.GAME_THREAD;
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        boolean afterPoint = pointSent;
        pointSent = false;
        if (!(packet instanceof Interact interact)) {
            return;
        }
        Interact.Action action = interact.action();
        if (Interact.Action.INTERACT_AT.equals(action)) {
            point(interact);
        } else if (Interact.Action.INTERACT.equals(action) && !(afterPoint && followsPoint(interact))) {
            flagAndMitigate(player, MitigationLadder.INTERACT);
        }
    }

    private void point(Interact interact) {
        pointSent = true;
        pointEntityId = interact.entityId();
        pointHand = interact.hand();
    }

    private boolean followsPoint(Interact interact) {
        return interact.entityId() == pointEntityId && Objects.equals(interact.hand(), pointHand);
    }
}
