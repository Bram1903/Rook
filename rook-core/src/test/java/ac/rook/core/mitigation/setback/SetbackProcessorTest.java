/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.setback;

import ac.rook.core.PlaySession;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.entity.EntitySession;
import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.mitigation.MitigationTrigger;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SetbackProcessorTest {

    private static final int HORSE = 9;
    private static final Vector3d SPAWN = Vector3d.of(0.5, 64.0, 0.5);
    private static final Rotation LOOKING = new Rotation(0.0F, 0.0F);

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
    private final WorldSession world = new WorldSession(session);

    @Test
    void goesBackToTheLastPlaceThatFits() {
        spawn();
        walkTo(0.5);
        walkTo(0.9); // no key is held

        setBackMoving(3.0);

        assertThat(setbacks()).containsExactly("setback 0.5 64.0 0.5");
    }

    @Test
    void aMoveTheServerNeverGotIsNoPlaceToGoBackTo() {
        spawn();
        walkTo(0.5);
        trigger.atNext(Play.Serverbound.MOVE_PLAYER_POS, Mitigation.MOVE_CANCELLED);
        walkTo(0.5005); // close enough to fit

        setBackMoving(3.0);

        assertThat(setbacks()).containsExactly("setback 0.5 64.0 0.5");
    }

    @Test
    void startsOneAtATime() {
        spawn();
        walkTo(0.5);

        setBackMoving(3.0);
        setBackMoving(3.0);

        assertThat(setbacks()).hasSize(1);
    }

    @Test
    void anAcceptedSetbackIsOverAndTheNextCanStart() {
        spawn();
        walkTo(0.5);
        setBackMoving(3.0);

        teleport(2);
        walkTo(0.5);
        assertThat(running(session.nanos())).isFalse();

        setBackMoving(3.0);
        assertThat(setbacks()).containsExactly("setback 0.5 64.0 0.5", "setback 0.5 64.0 0.5");
    }

    @Test
    void noMoveReachesTheServerBetweenASetbackAndItsTeleport() {
        spawn();
        walkTo(0.5);
        setBackMoving(3.0);

        byte[] before = move(3.1);

        teleport(2);
        byte[] after = move(0.51);

        assertThat(session.toServer()).doesNotContain(before).contains(after);
    }

    // from 26.3 the server puts the player where the accept says
    @Test
    void anAcceptOfAnotherPlaceIsCancelledAndTheTeleportSentAgain() {
        spawn();
        walkTo(0.5);
        int before = session.toServer().size();

        trigger.atNext(Play.Serverbound.ACCEPT_TELEPORTATION, Mitigation.MOVE_CANCELLED);
        teleport(2);

        assertThat(session.toServer()).hasSize(before);
        assertThat(setbacks()).containsExactly("setback 0.5 64.0 0.5");
    }

    @Test
    void aSetbackTheServerNeverSendsEndsAfterASecond() {
        spawn();
        walkTo(0.5);
        setBackMoving(3.0);
        long start = session.nanos();

        assertThat(running(start + 1_000_000_000L)).isTrue();
        assertThat(running(start + 1_100_000_000L)).isFalse();
    }

    @Test
    void aPlayerWithNoAcceptedPlaceYetStays() {
        setBackMoving(3.0);

        assertThat(setbacks()).isEmpty();
        assertThat(trigger.calls()).containsExactly("event SETBACK");
        assertThat(running(session.nanos())).isFalse();
    }

    @Test
    void aRiderGoesBackWithTheVehicleOneAtATime() {
        EntitySession entities = new EntitySession(world, null);
        spawn();
        walkTo(0.5);
        world.receive(entities.add(HORSE, EntityType.HORSE, 0.5, 64.0, 0.5));
        world.receive(entities.passengers(HORSE, session.player().user().entityId()));

        trigger.atNext(Play.Serverbound.CLIENT_TICK_END, Mitigation.SETBACK);
        session.tickEnd();
        trigger.atNext(Play.Serverbound.CLIENT_TICK_END, Mitigation.SETBACK);
        session.tickEnd();

        assertThat(setbacks()).containsExactly("setback vehicle");
    }

    private void spawn() {
        world.confirmed(() -> world.groundChunk(0, 0));
        teleport(1);
    }

    private void teleport(int id) {
        session.sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
            teleport.id(id);
            teleport.position(SPAWN);
            teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
            teleport.rotation(LOOKING);
            teleport.relatives(Set.of());
        });
        session.send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> {
            accept.id(id);
            accept.position(SPAWN);
            accept.rotation(LOOKING);
        });
    }

    private void walkTo(double x) {
        world.confirmed(() -> {});
        world.standAt(x, 64.0, 0.5);
    }

    private byte[] move(double x) {
        byte[] sent = session.send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(x, 64.0, 0.5));
            move.onGround(true);
        });
        session.tickEnd();
        return sent;
    }

    private void setBackMoving(double x) {
        world.confirmed(() -> {});
        trigger.atNext(Play.Serverbound.CLIENT_TICK_END, Mitigation.SETBACK);
        world.standAt(x, 64.0, 0.5);
    }

    private boolean running(long nanos) {
        return session.player().mitigations().setbacks().running(nanos);
    }

    private List<String> setbacks() {
        return trigger.calls().stream()
                .filter(call -> call.startsWith("setback"))
                .toList();
    }
}
