/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check;

import ac.rook.core.PlaySession;
import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.registry.RegisteredCheck;
import ac.rook.core.check.type.PositionCheck;
import ac.rook.core.check.type.RotationCheck;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// a position check is handed each position a move packet carries and a rotation check each rotation, after the trackers
// stored it
class MoveChecksTest {

    private static final List<String> CALLS = new ArrayList<>();

    @Test
    void handsEachMovePacketToTheChecksOfWhatItCarries() {
        CALLS.clear();
        PlaySession session = session(Release.V1_21_11);
        session.send(Play.Serverbound.MOVE_PLAYER_POS, move -> move.position(Vector3d.of(1.0, 64.0, 0.0)));
        session.send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(2.0, 64.0, 0.0));
            move.rotation(new Rotation(3.0F, 4.0F));
        });
        session.send(Play.Serverbound.MOVE_PLAYER_ROT, move -> move.rotation(new Rotation(5.0F, 6.0F)));
        session.send(Play.Serverbound.MOVE_PLAYER_STATUS_ONLY, move -> move.onGround(true));

        assertThat(CALLS)
                .containsExactly(
                        "position 1.0 stored 1.0",
                        "position 2.0 stored 2.0",
                        "rotation 3.0 stored 3.0",
                        "rotation 5.0 stored 5.0");
    }

    @Test
    void handsTheResponseOf264ThatCarriesWhereThePlayerIs() {
        CALLS.clear();
        PlaySession session = session(Release.V26_4);
        session.send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> {
            accept.id(1);
            accept.position(Vector3d.of(7.0, 64.0, 0.0));
            accept.rotation(new Rotation(8.0F, 0.0F));
        });

        assertThat(CALLS).containsExactly("position 7.0 stored 0.0", "rotation 8.0 stored -180.0");
    }

    private static PlaySession session(Release release) {
        CheckRegistry registry = new CheckRegistry(List.of(new RegisteredCheck(
                CheckInfo.of(CheckCategory.PACKET, "Counting", "Counts what it is handed"), Counting::new)));
        return new PlaySession(
                release, registry, new ConfigHolder(RookConfig.defaults(registry)), ViolationListener.none());
    }

    private static final class Counting implements PositionCheck, RotationCheck {

        @Override
        public void position(RookPlayer player, double x, double y, double z) {
            CALLS.add(
                    "position " + x + " stored " + player.positions().current().x());
        }

        @Override
        public void rotation(RookPlayer player, Rotation rotation) {
            CALLS.add("rotation " + rotation.yaw() + " stored "
                    + player.positions().current().yaw());
        }
    }
}
