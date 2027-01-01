/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.block;

import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.block.hit.BlockHit;
import ac.rook.core.player.action.block.hit.BlockHits;
import ac.rook.protocol.packet.ServerboundPacket;

public interface BlockHitCheck<P extends ServerboundPacket> extends PacketCheck<P>, TickEndCheck {

    @Override
    default void packet(RookPlayer player, P packet) {
        if (checks(packet) && failsAtPacket(player.blockHits().newest())) {
            failed(player, player.blockHits().newest());
        }
    }

    @Override
    default void tickEnd(RookPlayer player) {
        BlockHits hits = player.blockHits();
        for (int index = 0; index < hits.count(); index++) {
            BlockHit hit = hits.get(index);
            if (checks(hit) && failsLate(hit)) {
                failed(player, hit);
            }
        }
    }

    boolean checks(P packet);

    boolean checks(BlockHit hit);

    boolean failsAtPacket(BlockHit hit);

    boolean failsLate(BlockHit hit);

    void failed(RookPlayer player, BlockHit hit);
}
