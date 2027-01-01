/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation;

import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.state.TriState;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.network.payload.BrandPayload;
import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.dimension.DimensionType;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.field.entity.Entity;
import ac.rook.protocol.world.entity.data.field.entity.SharedFlag;
import ac.rook.protocol.world.entity.player.input.Input;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// the server writes the sprint back after a respawn. The new player of vanilla sends its start again, that of Forge
// has sent it, and also where it is
class ForgeRespawnTest {

    private static final Vector3d START = Vector3d.of(0.5, 66.0, 0.5);
    private static final double AIR_STEP = 0.98 * 0.02; // LivingEntity.travelInAir, forward 0.98
    private static final double SPRINT_AIR_STEP = 0.98 * 0.025999999; // Player.getFlyingSpeed

    private static final double GRAVITY_STEP = 0.08 * 0.98F; // LivingEntity.travelInAir

    private final WorldSession world = new WorldSession(Release.V1_21_11);

    @Test
    void forgeGoesOnSprintingWithoutASecondStart() {
        assertThat(firstMove("forge", SPRINT_AIR_STEP).impossible()).isFalse();
    }

    @Test
    void forgeIsNoFasterThanItsSprint() {
        assertThat(firstMove("forge", SPRINT_AIR_STEP * 1.5).impossible()).isTrue();
    }

    @Test
    void vanillaDoesNotSprintWithoutAStart() {
        assertThat(firstMove("vanilla", SPRINT_AIR_STEP).impossible()).isTrue();
    }

    @Test
    void forgeFallsFromItsFirstTickWithoutSendingWhereItIs() {
        assertThat(fallAfterSilentTick("forge").impossible()).isFalse();
    }

    @Test
    void vanillaSendsWhereItIsInItsFirstTick() {
        assertThat(fallAfterSilentTick("vanilla").impossible()).isTrue();
    }

    @Test
    void theStopOfForgeIsNoRepeat() {
        firstMove("forge", SPRINT_AIR_STEP);
        sprint(PlayerCommand.Action.STOP_SPRINTING);
        assertThat(world.player().flags().sprintingRepeated()).isEqualTo(TriState.FALSE);
    }

    @Test
    void aSecondStartOfForgeIsARepeat() {
        firstMove("forge", SPRINT_AIR_STEP);
        sprint(PlayerCommand.Action.START_SPRINTING);
        assertThat(world.player().flags().sprintingRepeated()).isEqualTo(TriState.TRUE);
    }

    @Test
    void theStopOfVanillaIsARepeat() {
        firstMove("vanilla", AIR_STEP);
        sprint(PlayerCommand.Action.STOP_SPRINTING);
        assertThat(world.player().flags().sprintingRepeated()).isEqualTo(TriState.TRUE);
    }

    private SimulationResult firstMove(String brand, double step) {
        spawnAgain(brand);
        world.session().send(Play.Serverbound.PLAYER_INPUT, input -> input.input(Input.EMPTY.withForward(true)));
        return result(Vector3d.of(START.x(), START.y(), START.z() + step));
    }

    private SimulationResult fallAfterSilentTick(String brand) {
        spawnAgain(brand);
        world.session().tickEnd();
        return result(Vector3d.of(START.x(), START.y() - GRAVITY_STEP, START.z()));
    }

    private SimulationResult result(Vector3d position) {
        move(position);
        SimulationResult result = world.player().simulation().result();
        assertThat(result.checked()).isTrue();
        return result;
    }

    private void spawnAgain(String brand) {
        world.session()
                .send(
                        Play.Serverbound.CUSTOM_PAYLOAD,
                        payload -> payload.payload(PayloadType.BRAND, BrandPayload.of(brand)));
        world.confirmed(() -> world.groundChunk(0, 0));
        world.session().send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        for (int tick = 0; tick < 3; tick++) {
            move(START);
        }
        sprint(PlayerCommand.Action.START_SPRINTING);
        move(START);
        world.confirmed(this::respawn);
        world.session().send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept.id(1));
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(START);
            move.rotation(new Rotation(0.0F, 0.0F));
        });
        world.session().send(Play.Serverbound.PLAYER_LOADED, _ -> {});
    }

    private void respawn() {
        world.session().sendToClient(Play.Clientbound.RESPAWN, respawn -> {
            respawn.commonPlayerSpawnInfo(
                    CommonPlayerSpawnInfo.of(DimensionType.OVERWORLD).withDimension(Dimension.OVERWORLD));
            respawn.dataToKeep(Set.of());
        });
        world.session().sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
            teleport.id(1);
            teleport.position(START);
            teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
            teleport.rotation(new Rotation(0.0F, 0.0F));
            teleport.relatives(Set.of());
        });
        world.session().sendToClient(Play.Clientbound.SET_ENTITY_DATA, data -> {
            data.entityId(world.player().user().entityId());
            data.entityData(EntityType.PLAYER).set(Entity.SHARED_FLAGS, Set.of(SharedFlag.SPRINTING));
        });
    }

    private void sprint(PlayerCommand.Action action) {
        world.session().send(Play.Serverbound.PLAYER_COMMAND, command -> {
            command.entityId(world.player().user().entityId());
            command.action(action);
        });
    }

    private void move(Vector3d position) {
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> move.position(position));
        world.session().tickEnd();
    }
}
