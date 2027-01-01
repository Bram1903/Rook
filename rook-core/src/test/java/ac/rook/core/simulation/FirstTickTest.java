/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation;

import ac.rook.core.PlaySession;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.movement.Relative;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;

class FirstTickTest {

    private static final Vector3d SPAWN = Vector3d.of(0.5, 64.0, 0.5);
    private static final Rotation LOOKING = new Rotation(0.0F, 0.0F);

    static List<Release> releases() {
        return List.of(Release.V1_21_4, Release.V26_4);
    }

    // the teleport adds to a velocity the client may have had the knockback in, or not
    @ParameterizedTest
    @MethodSource("releases")
    void aTeleportBehindAKnockbackInTheFirstTick(Release release) {
        List<Throwable> thrown = new ArrayList<>();
        Handler failures = failures(thrown);
        Logger logger = Logger.getLogger(PlaySession.class.getName());
        logger.addHandler(failures);
        WorldSession world = new WorldSession(release);
        world.confirmed(() -> world.groundChunk(0, 0));
        world.confirmed(() -> {
            world.session().sendToClient(Play.Clientbound.SET_ENTITY_MOTION, packet -> {
                packet.entityId(world.player().user().entityId());
                packet.motion(Vector3d.of(0.4, 0.4, 0.0));
            });
            world.session().sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
                teleport.id(1);
                teleport.position(SPAWN);
                teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
                teleport.rotation(LOOKING);
                teleport.relatives(Set.of(Relative.DELTA_X, Relative.DELTA_Y, Relative.DELTA_Z));
            });
        });
        world.session().send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        world.session().send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> {
            accept.id(1);
            accept.position(SPAWN);
            accept.rotation(LOOKING);
        });
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(SPAWN);
            move.rotation(LOOKING);
        });
        world.session().tickEnd();
        world.session().tickEnd();
        logger.removeHandler(failures);

        assertThat(thrown).isEmpty();
    }

    private static Handler failures(List<Throwable> thrown) {
        return new Handler() {
            @Override
            public void publish(LogRecord record) {
                if (record.getThrown() != null) {
                    thrown.add(record.getThrown());
                }
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        };
    }
}
