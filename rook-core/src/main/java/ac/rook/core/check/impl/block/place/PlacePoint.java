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
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.block.hit.BlockHit;
import ac.rook.core.player.action.block.hit.BlockHitText;
import ac.rook.core.player.action.block.hit.BlockHits;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.type.PacketTypes;

import java.util.Locale;

public final class PlacePoint implements PacketCheck<UseItemOn>, TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.BLOCK, "Place", "Point", "Clicked outside the hitbox of a block")
            .alertAt(3, 10)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    @Override
    public PacketTypes<UseItemOn> packetTypes() {
        return PacketTypes.of(Play.Serverbound.USE_ITEM_ON);
    }

    @Override
    public void packet(RookPlayer player, UseItemOn packet) {
        BlockHit hit = player.blockHits().newest();
        if (hit.pointOffFace()) {
            String details = String.format(
                    Locale.ROOT, "%s, %.5f blocks from the clicked face", BlockHitText.position(hit), hit.offFace());
            flagAndMitigate(player, MitigationLadder.PLACE, details);
        }
    }

    @Override
    public void tickEnd(RookPlayer player) {
        BlockHits hits = player.blockHits();
        for (int index = 0; index < hits.count(); index++) {
            BlockHit hit = hits.get(index);
            if (hit.pointOffLook() && !hit.pointOffFace()) {
                String details = BlockHitText.position(hit) + ", not where the player looked";
                flagAndMitigate(player, MitigationLadder.PLACE, details);
            }
        }
    }
}
