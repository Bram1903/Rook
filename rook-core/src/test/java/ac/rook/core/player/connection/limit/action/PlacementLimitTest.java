/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit.action;

import ac.rook.core.PlaySession;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.LimitLog;
import ac.rook.core.mitigation.recorded.cancel.CancelReason;
import ac.rook.core.world.WorldSession;
import ac.rook.core.world.change.prediction.Prediction;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PlacementLimitTest {

    private static final int MEASURED_TICKS = 260;
    private static final int LATE_TICKS = 10;
    private static final int HOTBAR = 36;
    private static final double EYE = 65.62;

    private final LimitLog log = new LimitLog();
    private final WorldSession world = session();

    @Test
    void cancelsABlockOnOneTheServerCancelledLongAgo() {
        place(63, 1);
        world.serverTick(() -> ack(1));
        late();
        place(64, 2);

        assertThat(log.alerted()).singleElement().asString().startsWith("GHOST_PLACEMENT BLOCK_PLACE no response for ");
        assertThat(log.reasons()).containsExactly(CancelReason.of(Limit.GHOST_PLACEMENT));
    }

    @Test
    void allowsABlockOnOneTheServerHasNotDecidedOn() {
        place(63, 1);
        late();
        place(64, 2);

        assertThat(log.alerted()).isEmpty();
    }

    @Test
    void allowsABlockOnOneConfirmedInTime() {
        place(63, 1);
        world.confirmed(() -> ack(1));
        place(63, 2);

        assertThat(log.alerted()).isEmpty();
    }

    @Test
    void sequencesUsedAgainEndTheSearch() {
        place(63, 6);
        place(64, 7);
        world.confirmed(() -> ack(6));
        place(65, 6);
        late();
        place(64, 7);

        assertThat(world.player().world().predictions().supportAck(7)).isEqualTo(Prediction.NOT_ACKED);
    }

    private void late() {
        for (int tick = 0; tick < LATE_TICKS; tick++) {
            world.serverTick(() -> {});
        }
    }

    private void place(int y, int sequence) {
        float pitch = (float) Math.toDegrees(Math.atan2(EYE - (y + 1), Math.hypot(2.0, 2.0)));
        world.session().send(Play.Serverbound.MOVE_PLAYER_ROT, move -> {
            move.rotation(new Rotation(135.0F, pitch));
            move.onGround(true);
        });
        world.session().tickEnd();
        world.session().send(Play.Serverbound.USE_ITEM_ON, use -> {
            use.hand(InteractionHand.MAIN_HAND);
            use.hitResult(BlockHitResult.of(new BlockPosition(5, y, 5), Direction.UP, new Vector3f(0.5F, 1.0F, 0.5F)));
            use.sequence(sequence);
        });
        world.session().tickEnd();
    }

    private void ack(int sequence) {
        world.session().sendToClient(Play.Clientbound.BLOCK_CHANGED_ACK, ack -> ack.sequence(sequence));
    }

    private WorldSession session() {
        CheckRegistry registry = new CheckRegistry(List.of());
        ConfigHolder config = new ConfigHolder(RookConfig.defaults(registry));
        WorldSession session = new WorldSession(
                new PlaySession(Release.V26_4, registry, config, ViolationListener.none(), log, log, true));
        session.confirmed(() -> session.groundChunk(0, 0));
        ItemStack stone = session.player().user().data().itemStack(ItemType.STONE, 64);
        session.confirmed(() -> session.setSlot(0, HOTBAR, stone));
        for (int tick = 0; tick < MEASURED_TICKS; tick++) {
            session.confirmed(() -> {});
            session.standAt(7.5, 64.0, 7.5);
        }
        return session;
    }
}
