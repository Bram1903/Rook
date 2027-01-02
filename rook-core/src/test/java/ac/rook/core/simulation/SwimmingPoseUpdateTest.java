/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation;

import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.field.entity.Entity;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.player.input.Input;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// Player.updatePlayerPose ends a pose of the server within a tick where the player can stand
class SwimmingPoseUpdateTest {

    private static final double STEP = 0.98 * 0.1; // LivingEntity.travel, forward 0.98
    private static final double FRICTION = 0.6F * 0.91F;

    private final WorldSession world = new WorldSession(Release.V1_21_11);
    private double z = 0.5;
    private double speed;

    @Test
    void thePlayerWalksOnWhereItsPingComesATickLater() {
        walk();
        int[] pings = swim();
        world.session().pong(pings[0]);
        assertThat(step()).isFalse();
        world.session().pong(pings[1]);
        assertThat(step()).isFalse();
    }

    @Test
    void itIsSlowInTheTickOfThePose() {
        walk();
        world.receive(swim());
        assertThat(step()).isTrue();
    }

    private void walk() {
        world.confirmed(() -> world.groundChunk(0, 0));
        world.session().send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        for (int tick = 0; tick < 3; tick++) {
            move();
        }
        world.session().send(Play.Serverbound.PLAYER_INPUT, input -> input.input(Input.EMPTY.withForward(true)));
        for (int tick = 0; tick < 5; tick++) {
            assertThat(step()).isFalse();
        }
    }

    private int[] swim() {
        return world.serverTick(() -> world.session().sendToClient(Play.Clientbound.SET_ENTITY_DATA, data -> {
            data.entityId(world.player().user().entityId());
            data.entityData(EntityType.PLAYER).set(Entity.POSE, Pose.SWIMMING);
        }));
    }

    private boolean step() {
        speed = speed * FRICTION + STEP;
        z += speed;
        move();
        assertThat(world.player().simulation().result().checked()).isTrue();
        return world.player().simulation().result().hasOffset();
    }

    private void move() {
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(0.5, 64.0, z));
            move.onGround(true);
        });
        world.session().tickEnd();
    }
}
