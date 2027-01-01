/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation;

import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateAttributes.AttributeSnapshot;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.attribute.AttributeModifier;
import ac.rook.protocol.world.entity.player.input.Input;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// LocalPlayer.aiStep ends a sprint against a wall, and the server may write its modifier once more behind that
class WallSprintTest {

    private static final float YAW = -10.0F;
    private static final double ALONG = 0.98 * Math.sin(Math.toRadians(-YAW));
    private static final double WALK = 0.1;
    private static final double SPRINT = 0.13;
    private static final double FRICTION = 0.6 * 0.91; // LivingEntity.travelInAir on stone
    private static final double AT_WALL = 1.0 - 0.3F;
    private static final Input FORWARD = Input.EMPTY.withForward(true).withSprint(true);

    private final WorldSession world = new WorldSession(Release.V1_21_11);
    private double x = 0.5;
    private double step;

    @Test
    void aSprintThatStartsAndStopsAgainWalks() {
        sprintIntoWall();

        assertThat(hasOffset(FORWARD, ALONG * WALK)).isFalse();
    }

    @Test
    void whoHoldsNoForwardKeyHasTheSpeedOfTheServer() {
        sprintIntoWall();
        double left = 0.98 * Math.cos(Math.toRadians(YAW));

        assertThat(hasOffset(Input.EMPTY.withLeft(true), left * WALK)).isTrue();
    }

    private void sprintIntoWall() {
        world.confirmed(() -> world.groundChunk(0, 0));
        world.confirmed(() -> {
            for (int at = 0; at < 4; at++) {
                world.block(at, 64, 1, BlockType.STONE);
                world.block(at, 65, 1, BlockType.STONE);
            }
        });
        world.session().send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        for (int tick = 0; tick < 3; tick++) {
            move(Input.EMPTY, 0.0);
        }
        command(PlayerCommand.Action.START_SPRINTING);
        assertThat(hasOffset(FORWARD, ALONG * SPRINT)).isFalse();
        command(PlayerCommand.Action.STOP_SPRINTING);
        assertThat(hasOffset(FORWARD, ALONG * WALK)).isFalse();
        AttributeModifier modifier = new AttributeModifier(
                Identifier.withDefaultNamespace("sprinting"), 0.3F, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        world.confirmed(() -> world.session().sendToClient(Play.Clientbound.UPDATE_ATTRIBUTES, packet -> {
            packet.entityId(world.player().user().entityId());
            packet.attributes(List.of(new AttributeSnapshot(Attribute.MOVEMENT_SPEED, 0.1F, List.of(modifier))));
        }));
    }

    private void command(PlayerCommand.Action action) {
        world.session().send(Play.Serverbound.PLAYER_COMMAND, command -> {
            command.entityId(world.player().user().entityId());
            command.action(action);
        });
    }

    private boolean hasOffset(Input held, double pushed) {
        move(held, pushed);
        SimulationResult result = world.player().simulation().result();
        assertThat(result.checked()).isTrue();
        return result.hasOffset();
    }

    private void move(Input held, double pushed) {
        step = step * FRICTION + pushed;
        x += step;
        world.session().send(Play.Serverbound.PLAYER_INPUT, input -> input.input(held));
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(x, 64.0, AT_WALL));
            move.rotation(new Rotation(YAW, 0.0F));
            move.onGround(true);
            move.horizontalCollision(held.forward());
        });
        world.session().tickEnd();
    }
}
