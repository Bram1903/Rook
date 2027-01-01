/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.block.place;

import ac.rook.core.check.impl.block.BlockHitCheck;
import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.block.hit.BlockHit;
import ac.rook.core.player.action.block.hit.BlockHitText;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.type.PacketTypes;

public final class PlaceRaycast implements BlockHitCheck<UseItemOn> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.BLOCK, "Place", "Raycast", "Placed without looking at the block")
            .alertAt(1, 5)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    @Override
    public PacketTypes<UseItemOn> packetTypes() {
        return PacketTypes.of(Play.Serverbound.USE_ITEM_ON);
    }

    @Override
    public boolean checks(UseItemOn packet) {
        return true;
    }

    @Override
    public boolean checks(BlockHit hit) {
        return hit.kind() == BlockHit.Kind.USE_ITEM_ON;
    }

    @Override
    public boolean failsAtPacket(BlockHit hit) {
        return hit.missesFromPosition();
    }

    @Override
    public boolean failsLate(BlockHit hit) {
        return hit.lateOffFace();
    }

    @Override
    public void failed(RookPlayer player, BlockHit hit) {
        flagAndMitigate(player, MitigationLadder.PLACE, BlockHitText.raycast(hit));
    }
}
