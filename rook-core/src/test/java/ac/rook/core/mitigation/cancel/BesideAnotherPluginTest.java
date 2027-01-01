/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.cancel;

import ac.rook.core.LabelledClient;
import ac.rook.core.PipelineSession;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.mitigation.MitigationTrigger;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.pipeline.Position;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// the server's position apart from the client's, with the test as a plugin between them that holds, cancels and writes
// packets as another anticheat does
class BesideAnotherPluginTest {

    private static final long TICK = 50_000_000L;
    private static final Vector3d SPAWN = Vector3d.of(0.5, 64.0, 0.5);
    private static final Rotation LOOKING = new Rotation(0.0F, 0.0F);

    private final MitigationTrigger trigger = new MitigationTrigger();
    private final CheckRegistry registry = trigger.registry();
    private final PipelineSession session = new PipelineSession(Release.V26_4, registry);
    private final LabelledClient client = new LabelledClient(session);
    private final List<byte[]> held = new ArrayList<>();

    @Test
    void aPacketHasTheSameSerialAtTheClientsPositionAndTheServers() {
        List<Long> serials = new ArrayList<>();
        session.rook()
                .events(Position.CLIENT)
                .after(Play.Serverbound.ATTACK, (_, context) -> serials.add(context.serial()));
        session.rook()
                .events(Position.SERVER)
                .after(Play.Serverbound.ATTACK, (_, context) -> serials.add(context.serial()));
        client.attack(5);
        client.tickEnd();

        assertThat(serials).hasSize(2);
        assertThat(serials.get(0)).isEqualTo(serials.get(1));
    }

    @Test
    void anAttackMarkedAtTheClientsPositionIsCancelledAtTheServersAndThePluginBetweenSawIt() {
        client.attack(5);
        client.move(1);
        trigger.atNext(Play.Serverbound.CLIENT_TICK_END, Mitigation.ATTACK_SHORT);
        client.tickEnd();

        assertThat(client.named(session.betweenSaw())).containsExactly("attack 5", "move 1", "tick end");
        assertThat(client.named(session.toServer())).containsExactly("move 1", "tick end");
    }

    @Test
    void whatIsCancelledInAnUnloadedChunkIsSeenByThePluginBetween() {
        PipelineSession unsent = new PipelineSession(Release.V26_4, CheckRegistry.standard());
        spawn(unsent);
        byte[] use = unsent.send(Play.Serverbound.USE_ITEM_ON, packet -> {
            packet.hand(InteractionHand.MAIN_HAND);
            packet.hitResult(
                    BlockHitResult.of(new BlockPosition(0, 63, 0), Direction.UP, new Vector3f(0.5F, 1.0F, 0.5F)));
        });
        byte[] start = unsent.send(Play.Serverbound.PLAYER_ACTION, packet -> {
            packet.action(PlayerAction.Action.START_DESTROY_BLOCK);
            packet.position(new BlockPosition(0, 63, 0));
            packet.direction(Direction.UP);
        });
        byte[] move =
                unsent.send(Play.Serverbound.MOVE_PLAYER_POS, packet -> packet.position(Vector3d.of(1.5, 64.0, 0.5)));
        byte[] end = unsent.send(Play.Serverbound.CLIENT_TICK_END, _ -> {});

        assertThat(unsent.betweenSaw()).containsExactly(use, start, move, end);
        assertThat(unsent.toServer()).containsExactly(end);
    }

    private static void spawn(PipelineSession session) {
        List<Integer> pings = new ArrayList<>();
        session.rook().events(Position.CLIENT).after(Play.Clientbound.PING, (packet, _) -> pings.add(packet.id()));
        session.advanceTo(TICK);
        session.serverTickStart();
        session.serverTickEnd();
        pings.forEach(ping -> session.send(Play.Serverbound.PONG, pong -> pong.id(ping)));
        session.sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
            teleport.id(1);
            teleport.position(SPAWN);
            teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
            teleport.rotation(LOOKING);
            teleport.relatives(Set.of());
        });
        session.send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> {
            accept.id(1);
            accept.position(SPAWN);
            accept.rotation(LOOKING);
        });
        session.send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        session.send(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        session.betweenSaw().clear();
        session.toServer().clear();
    }

    @Test
    void aTickThePluginBetweenHoldsAndLetsGoAtItsEndLosesTheSamePacketAndKeepsTheOrder() {
        session.between((packet, between) -> {
            held.add(packet);
            if (is(packet, Play.Serverbound.CLIENT_TICK_END)) {
                held.forEach(between::passToServer);
                held.clear();
            }
        });
        client.move(0);
        client.attack(5);
        client.move(1);
        assertThat(session.toServer()).isEmpty();
        trigger.atNext(Play.Serverbound.CLIENT_TICK_END, Mitigation.ATTACK_SHORT);
        client.tickEnd();

        assertThat(client.named(session.toServer())).containsExactly("move 0", "move 1", "tick end");
    }

    @Test
    void aTickEndThePluginBetweenCancelsClosesTheHoldAtTheNextPacket() {
        session.between((packet, between) -> {
            if (!is(packet, Play.Serverbound.CLIENT_TICK_END)) {
                between.passToServer(packet);
            }
        });
        client.attack(5);
        client.move(1);
        trigger.atNext(Play.Serverbound.CLIENT_TICK_END, Mitigation.ATTACK_SHORT);
        client.tickEnd();
        assertThat(session.toServer()).isEmpty();

        client.move(2);
        client.move(3);

        assertThat(client.named(session.toServer())).containsExactly("move 1", "move 2", "move 3");
        assertThat(session.player().serverHold().waiting().empty()).isTrue();
    }

    @Test
    void aPacketThePluginBetweenWritesReachesTheServerWhereItArrives() {
        byte[] own = session.encode(Play.Serverbound.MOVE_PLAYER_STATUS_ONLY, _ -> {});
        client.label("own move", own);
        session.between((packet, between) -> {
            between.passToServer(packet);
            if (is(packet, Play.Serverbound.ATTACK)) {
                between.passToServer(own.clone());
            }
        });
        client.attack(5);
        client.move(1);
        trigger.atNext(Play.Serverbound.CLIENT_TICK_END, Mitigation.ATTACK_SHORT);
        client.tickEnd();
        client.move(3);

        assertThat(client.named(session.toServer())).containsExactly("own move", "move 1", "tick end", "move 3");
    }

    @Test
    void aMarkedPacketThePluginBetweenCancelledLeavesNothingBehind() {
        session.between((packet, between) -> {
            if (!is(packet, Play.Serverbound.ATTACK)) {
                between.passToServer(packet);
            }
        });
        trigger.atNext(Play.Serverbound.CLIENT_TICK_END, Mitigation.ATTACK_SHORT);
        client.tickEnd();
        client.attack(6);
        client.move(1);
        client.tickEnd();
        client.move(2);

        assertThat(client.named(session.toServer())).containsExactly("tick end", "move 1", "tick end", "move 2");
        assertThat(session.player().serverHold().waiting().empty()).isTrue();
    }

    // a packet's id is its first byte in play
    private boolean is(byte[] packet, PacketType<?> type) {
        return packet[0] == session.encode(type, _ -> {})[0];
    }
}
