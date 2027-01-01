/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback;

import ac.rook.core.PlaySession;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.MitigationActions;
import ac.rook.core.mitigation.MitigationListener;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.movement.Relative;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RepeatedSetbackTest {

    private static final double GROUND = 64.0;
    private static final int TICKS = 60;

    private final CheckRegistry registry = CheckRegistry.standard();
    private final ServerFall server = new ServerFall();
    private final WorldSession session = new WorldSession(new PlaySession(
            Release.V1_21_11,
            registry,
            new ConfigHolder(RookConfig.of(registry, Map.of("checks.max-flags", "0"))),
            ViolationListener.none(),
            MitigationListener.none(),
            server,
            true));

    // LivingEntity.calculateFallPower: the first 3 blocks are safe, and each one past them takes one health
    @ParameterizedTest
    @ValueSource(ints = {2, 5, 12, 20, 40})
    void aFallWithNoSetbackAcceptedCostsWhatItDoesInVanilla(int blocks) {
        session.confirmed(() -> session.groundChunk(0, 0));
        session.standAt(8.5, GROUND, 8.5);
        server.positions.add(new SetbackPosition(Vector3d.of(8.5, GROUND + blocks, 8.5), 0.0, 0.0));

        for (int tick = 0; tick < TICKS; tick++) {
            acceptElsewhere(session.serverTick(server::tick));
        }

        assertThat(server.at.y()).isEqualTo(GROUND);
        assertThat(server.damage).isEqualTo(Math.max(0, blocks - 3));
    }

    // ServerGamePacketListenerImpl.teleport: the newest teleport is where the player is, whatever came before
    @Test
    void aSetbackNeverUndoesATeleportSentAfterIt() {
        session.confirmed(() -> session.groundChunk(0, 0));
        session.standAt(8.5, GROUND, 8.5);
        SetbackPosition before = new SetbackPosition(Vector3d.of(2.5, GROUND, 2.5), 0.0, 0.0);
        SetbackPosition elsewhere = new SetbackPosition(Vector3d.of(12.5, GROUND, 12.5), 0.0, 0.0);
        server.positions.add(before);
        server.positions.add(elsewhere);

        int[] first = session.serverTick(server::tick);
        int[] second = session.serverTick(server::tick);
        accept(first, 1, before);
        accept(second, 2, elsewhere);
        session.session().tickEnd();

        assertThat(server.positions).extracting(SetbackPosition::position).containsOnly(elsewhere.position());
    }

    // ClientPacketListener.handleMovePlayer adds a relative teleport to where the client is by then
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void aFarMoveIsSetBackUnderARelativeTeleportAlone(boolean relative) {
        stand();
        Set<Relative> relatives = relative ? Set.of(Relative.X, Relative.Y, Relative.Z) : Set.of();
        session.serverTick(() -> server.teleport(Vector3d.of(0.0, relative ? 0.0 : GROUND, 0.0), relatives));
        moveFar();

        assertThat(server.positions.isEmpty()).isEqualTo(!relative);
    }

    @Test
    void aSetbackKeepsWhatARelativeTeleportStillAdds() {
        stand();
        session.serverTick(() -> server.teleport(Vector3d.of(4.0, GROUND, 0.0), Set.of(Relative.X, Relative.Z)));
        moveFar();

        assertThat(server.positions).extracting(SetbackPosition::position).containsOnly(Vector3d.of(12.5, GROUND, 8.5));
    }

    // the client may be where only a cancelled move has brought it
    @Test
    void aRelativeTeleportGoesOnFromTheLastAcceptedPlace() {
        stand();
        Set<Relative> all = Set.of(Relative.X, Relative.Y, Relative.Z);
        int[] pings = session.serverTick(() -> server.teleport(Vector3d.of(0.0, 0.0, 0.0), all));
        moveFar();
        accept(pings, 1, new SetbackPosition(Vector3d.of(12.5, GROUND, 8.5), 0.0, 0.0));
        session.session().tickEnd();

        assertThat(server.positions).extracting(SetbackPosition::position).containsOnly(Vector3d.of(8.5, GROUND, 8.5));
    }

    private void stand() {
        session.confirmed(() -> session.groundChunk(0, 0));
        session.standAt(8.5, GROUND, 8.5);
        for (int tick = 0; tick < 5; tick++) {
            session.confirmed(() -> {});
            session.session().send(Play.Serverbound.MOVE_PLAYER_STATUS_ONLY, move -> move.onGround(true));
            session.session().tickEnd();
        }
    }

    private void moveFar() {
        session.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(9.5, GROUND, 8.5));
            move.onGround(true);
        });
        session.session().tickEnd();
    }

    private void acceptElsewhere(int[] pings) {
        if (server.last == null) {
            session.receive(pings);
        } else {
            accept(pings, server.teleport, server.last);
        }
        session.session().tickEnd();
    }

    private void accept(int[] pings, int id, SetbackPosition place) {
        Vector3d position = place.position();
        session.session().pong(pings[0]);
        session.session().send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept.id(id));
        session.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(position.x(), position.y() + 1.0, position.z()));
            move.rotation(new Rotation(0.0F, 0.0F));
            move.onGround(false);
        });
        session.session().pong(pings[1]);
    }

    // what the server does with each place
    private final class ServerFall implements MitigationActions {

        private final Queue<SetbackPosition> positions = new ArrayDeque<>();
        private Vector3d at = Vector3d.of(8.5, GROUND, 8.5);
        private double fallen;
        private int damage;
        private int teleport;
        private @Nullable SetbackPosition last;

        @Override
        public void setback(RookPlayer player, List<SetbackPosition> positions) {
            this.positions.addAll(positions);
        }

        private void tick() {
            SetbackPosition place = positions.poll();
            last = place;
            if (place == null) {
                return;
            }
            fallen = place.fallenFrom(at, fallen);
            if ((place.lands() || at.equals(place.position()))
                    && place.position().y() == GROUND) {
                damage += Math.max(0, (int) Math.floor(fallen - 3.0));
                fallen = 0.0;
            }
            at = place.position();
            teleport(at, Set.of());
        }

        private void teleport(Vector3d position, Set<Relative> relatives) {
            teleport++;
            session.session().sendToClient(Play.Clientbound.PLAYER_POSITION, packet -> {
                packet.id(teleport);
                packet.position(position);
                packet.motion(Vector3d.of(0.0, 0.0, 0.0));
                packet.rotation(new Rotation(0.0F, 0.0F));
                packet.relatives(relatives);
            });
        }
    }
}
