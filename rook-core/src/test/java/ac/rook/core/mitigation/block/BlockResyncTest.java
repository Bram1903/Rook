/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.block;

import ac.rook.core.LabelledClient;
import ac.rook.core.PlaySession;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.mitigation.MitigationTrigger;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class BlockResyncTest {

    private static final int USES_PAST_THE_LIMIT = 9;

    private final MitigationTrigger trigger = new MitigationTrigger();
    private final CheckRegistry registry = trigger.registry();
    private final PlaySession session = new PlaySession(
            Release.V26_4,
            registry,
            new ConfigHolder(RookConfig.defaults(registry)),
            ViolationListener.none(),
            trigger,
            trigger,
            true);
    private final LabelledClient client = new LabelledClient(session);
    private int ponged;

    @Test
    void aCancelledBreakNeverReachesTheServerAndIsAcknowledged() {
        client.label("break", session.send(Play.Serverbound.PLAYER_ACTION, packet -> {
            packet.action(PlayerAction.Action.STOP_DESTROY_BLOCK);
            packet.position(new BlockPosition(1, 64, 2));
            packet.direction(Direction.NORTH);
            packet.sequence(7);
        }));
        int serverBefore = session.toClient().size();
        trigger.atNext(Play.Serverbound.CLIENT_TICK_END, Mitigation.BLOCK_BREAK_SHORT);
        client.tickEnd();

        assertThat(client.named(session.toServer())).containsExactly("tick end");
        assertThat(trigger.calls()).containsExactly("event BLOCK_BREAK_SHORT");
        assertThat(session.toClient().subList(serverBefore, session.toClient().size()))
                .contains("server's");
    }

    @Test
    void aBreakInALaterTickWhileTheMitigationLastsNeverReachesTheServer() {
        trigger.atNext(Play.Serverbound.CLIENT_TICK_END, Mitigation.BLOCK_BREAK_SHORT);
        client.tickEnd();
        client.label("break", session.send(Play.Serverbound.PLAYER_ACTION, packet -> {
            packet.action(PlayerAction.Action.STOP_DESTROY_BLOCK);
            packet.position(new BlockPosition(1, 64, 2));
            packet.direction(Direction.NORTH);
            packet.sequence(7);
        }));
        client.tickEnd();

        assertThat(client.named(session.toServer())).containsExactly("tick end", "tick end");
    }

    @Test
    void aCancelledUseSendsTheInventoryAgain() {
        useItemOn();
        trigger.atNext(Play.Serverbound.CLIENT_TICK_END, Mitigation.BLOCK_PLACE_SHORT);
        client.tickEnd();

        assertThat(client.named(session.toServer())).containsExactly("tick end");
        assertThat(trigger.calls()).containsExactly("event BLOCK_PLACE_SHORT", "resync inventory");
    }

    @Test
    void anItemUseTheClickLimitCancelsSendsTheInventoryAgainAndIsAcknowledged() {
        int serverBefore = session.toClient().size();
        for (int use = 1; use <= USES_PAST_THE_LIMIT; use++) {
            int sequence = use;
            client.label("use", session.send(Play.Serverbound.USE_ITEM, packet -> {
                packet.hand(InteractionHand.MAIN_HAND);
                packet.sequence(sequence);
                packet.rotation(new Rotation(0.0F, 0.0F));
            }));
        }
        client.tickEnd();

        assertThat(client.named(session.toServer())).hasSizeLessThan(USES_PAST_THE_LIMIT);
        assertThat(resyncs()).isEqualTo(1);
        assertThat(session.toClient().subList(serverBefore, session.toClient().size()))
                .contains("server's");
    }

    @Test
    void manyCancelledUsesAreAcknowledgedTwiceAServerTick() {
        useItems(1, 100);
        session.serverTickStart();
        session.serverTickEnd();

        assertThat(session.toClient().stream().filter("server's"::equals)).hasSize(2);
    }

    // what is cancelled never gets to the packet-limiter of Paper, which has the same limit
    @Test
    void aClientOfWhichTooManyPacketsAreCancelledIsDisconnected() {
        for (int tick = 0; tick < 3; tick++) {
            useItems(tick * 1_000 + 1, 1_000);
            client.tickEnd();
        }
        assertThat(session.closed()).isNull();

        useItems(3_001, 1_000);
        assertThat(session.closed()).startsWith("Rook");
    }

    private void useItems(int firstSequence, int count) {
        for (int use = 0; use < count && session.closed() == null; use++) {
            int sequence = firstSequence + use;
            session.send(Play.Serverbound.USE_ITEM, packet -> {
                packet.hand(InteractionHand.MAIN_HAND);
                packet.sequence(sequence);
                packet.rotation(new Rotation(0.0F, 0.0F));
            });
        }
    }

    @Test
    void manyUsesInOneTickSendTheInventoryOnce() {
        for (int use = 0; use < USES_PAST_THE_LIMIT; use++) {
            useItemOn();
        }
        trigger.atNext(Play.Serverbound.CLIENT_TICK_END, Mitigation.BLOCK_PLACE_SHORT);
        client.tickEnd();

        assertThat(client.named(session.toServer())).containsExactly("tick end");
        receiveEverything();
        assertThat(resyncs()).isEqualTo(1);
    }

    @Test
    void theNextInventoryWaitsUntilTheClientHasTheLast() {
        cancelAUse();
        cancelAUse();
        cancelAUse();
        assertThat(resyncs()).isEqualTo(1);

        receiveEverything();
        assertThat(resyncs()).isEqualTo(2);
    }

    @Test
    void aClientThatEndsNoTickGetsTheNextInventoryToo() {
        useItems(1, USES_PAST_THE_LIMIT);
        receiveEverything();
        long first = resyncs();
        useItems(USES_PAST_THE_LIMIT + 1, 1);
        receiveEverything();

        assertThat(first).isEqualTo(1);
        assertThat(resyncs()).isEqualTo(2);
    }

    private void receiveEverything() {
        session.serverTick();
        List<Integer> pings = session.pings();
        pings.subList(ponged, pings.size()).forEach(session::pong);
        ponged = pings.size();
    }

    private void cancelAUse() {
        trigger.atNext(Play.Serverbound.CLIENT_TICK_END, Mitigation.BLOCK_PLACE_SHORT);
        useItemOn();
        client.tickEnd();
    }

    private long resyncs() {
        return trigger.calls().stream().filter("resync inventory"::equals).count();
    }

    // the server places nothing until the accept, and resends the block alone
    @Test
    void aUseAheadOfAnAcceptSendsTheInventoryBehindIt() {
        session.sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
            teleport.id(1);
            teleport.position(Vector3d.of(0.0, 64.0, 0.0));
            teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
            teleport.rotation(new Rotation(0.0F, 0.0F));
            teleport.relatives(Set.of());
        });
        useItemOn();
        client.tickEnd();
        assertThat(trigger.calls()).isEmpty();

        client.label("accept", session.send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> {
            accept.id(1);
            accept.position(Vector3d.of(0.0, 64.0, 0.0));
            accept.rotation(new Rotation(0.0F, 0.0F));
        }));
        client.tickEnd();
        client.tickEnd();

        assertThat(trigger.calls()).containsExactly("resync inventory");
    }

    private void useItemOn() {
        client.label("use", session.send(Play.Serverbound.USE_ITEM_ON, packet -> {
            packet.hand(InteractionHand.MAIN_HAND);
            packet.hitResult(
                    BlockHitResult.of(new BlockPosition(1, 64, 2), Direction.UP, new Vector3f(0.5F, 1.0F, 0.5F)));
            packet.sequence(8);
        }));
    }
}
