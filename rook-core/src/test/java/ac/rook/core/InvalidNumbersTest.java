/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core;

import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.function.ObjDoubleConsumer;

import static org.assertj.core.api.Assertions.assertThat;

// a number that is none closes the connection, in every packet that has a position or a rotation
class InvalidNumbersTest {

    private static final double[] INVALID = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY};
    private static final Vector3d POSITION = Vector3d.of(0.5, 64.0, 0.5);
    private static final Rotation ROTATION = new Rotation(0.0F, 0.0F);

    @ParameterizedTest
    @EnumSource
    void anInvalidNumberClosesTheConnection(Field field) {
        for (double number : INVALID) {
            assertThat(closedBy(field, number)).as("%s", number).contains("an invalid minecraft:");
        }
    }

    @ParameterizedTest
    @EnumSource
    void anyOtherNumberDoesNot(Field field) {
        for (double number : new double[] {0.5, -0.5, 1.0E30}) {
            assertThat(closedBy(field, number)).as("%s", number).isNull();
        }
    }

    private static String closedBy(Field field, double number) {
        PlaySession session = new PlaySession(field.release);
        field.sends.accept(session, number);
        return session.closed();
    }

    private enum Field {
        MOVE_X((session, number) -> move(session, Vector3d.of(number, 64.0, 0.5))),
        MOVE_Y((session, number) -> move(session, Vector3d.of(0.5, number, 0.5))),
        MOVE_Z((session, number) -> move(session, Vector3d.of(0.5, 64.0, number))),
        MOVE_AND_LOOK_POSITION((session, number) -> moveAndLook(session, Vector3d.of(number, 64.0, 0.5), ROTATION)),
        MOVE_AND_LOOK_YAW((session, number) -> moveAndLook(session, POSITION, yaw(number))),
        LOOK_YAW((session, number) -> look(session, yaw(number))),
        LOOK_PITCH((session, number) -> look(session, new Rotation(0.0F, (float) number))),
        VEHICLE_POSITION((session, number) -> moveVehicle(session, Vector3d.of(number, 64.0, 0.5), ROTATION)),
        VEHICLE_YAW((session, number) -> moveVehicle(session, POSITION, yaw(number))),
        ACCEPTED_POSITION((session, number) -> accept(session, Vector3d.of(number, 64.0, 0.5), ROTATION)),
        ACCEPTED_YAW((session, number) -> accept(session, POSITION, yaw(number))),
        USE_ITEM_YAW((session, number) -> session.send(Play.Serverbound.USE_ITEM, use -> {
            use.hand(InteractionHand.MAIN_HAND);
            use.sequence(1);
            use.rotation(yaw(number));
        })),
        USE_ITEM_ON_CURSOR((session, number) -> session.send(Play.Serverbound.USE_ITEM_ON, use -> {
            use.hand(InteractionHand.MAIN_HAND);
            use.sequence(1);
            use.hitResult(BlockHitResult.of(
                    new BlockPosition(0, 63, 0), Direction.UP, new Vector3f((float) number, 1.0F, 0.5F)));
        })),
        INTERACT_POSITION(
                Release.V1_21_4,
                (session, number) -> session.send(Play.Serverbound.INTERACT, interact -> {
                    interact.entityId(5);
                    interact.action(Interact.Action.INTERACT_AT);
                    interact.hand(InteractionHand.MAIN_HAND);
                    interact.position(Vector3d.of(number, 1.0, 0.0));
                }));

        private final Release release;
        private final ObjDoubleConsumer<PlaySession> sends;

        Field(ObjDoubleConsumer<PlaySession> sends) {
            this(Release.V26_4, sends);
        }

        Field(Release release, ObjDoubleConsumer<PlaySession> sends) {
            this.release = release;
            this.sends = sends;
        }

        private static Rotation yaw(double yaw) {
            return new Rotation((float) yaw, 0.0F);
        }

        private static void move(PlaySession session, Vector3d position) {
            session.send(Play.Serverbound.MOVE_PLAYER_POS, move -> move.position(position));
        }

        private static void moveAndLook(PlaySession session, Vector3d position, Rotation rotation) {
            session.send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
                move.position(position);
                move.rotation(rotation);
            });
        }

        private static void look(PlaySession session, Rotation rotation) {
            session.send(Play.Serverbound.MOVE_PLAYER_ROT, move -> move.rotation(rotation));
        }

        private static void moveVehicle(PlaySession session, Vector3d position, Rotation rotation) {
            session.send(Play.Serverbound.MOVE_VEHICLE, move -> {
                move.position(position);
                move.rotation(rotation);
            });
        }

        private static void accept(PlaySession session, Vector3d position, Rotation rotation) {
            session.send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> {
                accept.id(1);
                accept.position(position);
                accept.rotation(rotation);
            });
        }
    }
}
