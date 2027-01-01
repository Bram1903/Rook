/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.block.fastbreak;

import ac.rook.core.player.action.block.dig.DigSession;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateAttributes.AttributeSnapshot;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// the server sends the efficiency of a tool once the client holds it, so it may come behind the start of a break
class LateEfficiencyTest {

    private static final int PEARL = 0;
    private static final int SHOVEL = 1;
    private static final double EFFICIENCY = 26.0; // of the fifth level

    private final DigSession dig = new DigSession(Release.V1_21_11);

    @BeforeEach
    void abortABreakByHand() {
        dig.hotbar(PEARL, ItemType.ENDER_PEARL);
        dig.hotbar(SHOVEL, ItemType.DIAMOND_SHOVEL);
        dig.placed(DigSession.X, DigSession.Y, DigSession.Z, BlockType.GRASS_BLOCK);
        dig.startBreak();
        dig.breakingTick();
        dig.abort(DigSession.X, DigSession.Y, DigSession.Z);
        dig.tickEnd();
        dig.select(SHOVEL);
        dig.tickEnd();
    }

    @Test
    void finishesTheTickAfterTheStart() {
        int[] pings = dig.world().serverTick(this::sendEfficiency);
        dig.session().pong(pings[0]);
        dig.startBreak();
        dig.session().pong(pings[1]);
        finish();

        assertThat(dig.level(FastBreakSpeed.INFO)).isZero();
        assertThat(dig.level(FastBreakTool.INFO)).isZero();
    }

    @Test
    void isTooFastWithoutIt() {
        dig.startBreak();
        finish();

        assertThat(dig.level(FastBreakSpeed.INFO)).isEqualTo(1);
    }

    private void finish() {
        dig.finish(DigSession.X, DigSession.Y, DigSession.Z, Direction.NORTH);
        dig.breakingTick();
    }

    private void sendEfficiency() {
        dig.session().sendToClient(Play.Clientbound.UPDATE_ATTRIBUTES, packet -> {
            packet.entityId(dig.player().user().entityId());
            packet.attributes(List.of(AttributeSnapshot.of(Attribute.MINING_EFFICIENCY, EFFICIENCY)));
        });
    }
}
