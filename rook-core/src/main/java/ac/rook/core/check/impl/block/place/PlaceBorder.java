/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.block.place;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.item.component.DataComponentType;

public final class PlaceBorder implements PacketCheck<UseItemOn> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.BLOCK, "Place", "Border", "Clicked a block outside the world border")
            .alertAt(3, 10)
            .banAt(20)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    @Override
    public PacketTypes<UseItemOn> packetTypes() {
        return PacketTypes.of(Play.Serverbound.USE_ITEM_ON);
    }

    @Override
    public void packet(RookPlayer player, UseItemOn use) {
        if (player.world().border().certainlyOutside(use.x(), use.z())) {
            flagAndMitigate(player, MitigationLadder.PLACE, use.x() + " " + use.y() + " " + use.z());
        } else if (clicksBorder(use) && !mayPickBorder(player)) {
            flagAndMitigate(player, MitigationLadder.PLACE, "clicked the world border");
        } else if (player.blockHits().newest().offBorder()) {
            flagAndMitigate(player, MitigationLadder.PLACE, "clicked the world border at the wrong position");
        }
    }

    private static boolean clicksBorder(UseItemOn use) {
        BlockHitResult hit = use.hitResult();
        return hit != null && hit.worldBorderHit();
    }

    // only AttackRange.getClosesetHit clips the border
    private static boolean mayPickBorder(RookPlayer player) {
        return player.inventory().picked().has(DataComponentType.ATTACK_RANGE).canBeTrue()
                || player.inventory().usingItem().using().canBeTrue();
    }
}
