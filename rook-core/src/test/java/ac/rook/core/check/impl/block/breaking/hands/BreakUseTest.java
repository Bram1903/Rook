/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.block.breaking.hands;

import ac.rook.core.player.action.block.dig.DigSession;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class BreakUseTest {

    private static final int USES = 4;

    private DigSession dig;
    private int sequence = 100;

    @BeforeEach
    void startBreak() {
        dig = new DigSession(Release.V1_21_11);
        dig.placed(DigSession.X, DigSession.Y, DigSession.Z, BlockType.DIRT);
        dig.startBreak();
    }

    @Test
    void flagsAnIdleBreakOnce() {
        dig.tickEnd();
        for (int use = 0; use < USES; use++) {
            use();
            dig.tickEnd();
        }
        assertEquals(1, dig.level(BreakUse.INFO));
    }

    @Test
    void flagsEveryUseWhileSwinging() {
        for (int use = 0; use < USES; use++) {
            use();
            dig.breakingTick();
        }
        assertEquals(USES, dig.level(BreakUse.INFO));
    }

    @Test
    void allowsUsesAfterAnAbort() {
        dig.abort(DigSession.X, DigSession.Y, DigSession.Z);
        dig.tickEnd();
        for (int use = 0; use < USES; use++) {
            use();
            dig.breakingTick();
        }
        assertEquals(0, dig.level(BreakUse.INFO));
    }

    private void use() {
        dig.session().send(Play.Serverbound.USE_ITEM, packet -> {
            packet.hand(InteractionHand.MAIN_HAND);
            packet.sequence(++sequence);
            packet.rotation(DigSession.AT_DIRT);
        });
    }
}
