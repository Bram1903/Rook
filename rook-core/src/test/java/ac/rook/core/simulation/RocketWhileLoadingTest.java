/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation;

import ac.rook.core.entity.EntitySession;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.dimension.DimensionType;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.field.entity.Entity;
import ac.rook.protocol.world.entity.data.field.entity.SharedFlag;
import ac.rook.protocol.world.entity.data.field.projectile.FireworkRocketEntity;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// LocalPlayer.tick waits for the level to load, and a rocket already pulls the player along: FireworkRocketEntity.tick
class RocketWhileLoadingTest {

    private static final int ROCKET = 7;
    private static final double PULLED = 0.1 + 1.5 * 0.5; // FireworkRocketEntity.tick, straight ahead from rest
    private static final double DRAG = 0.99F; // LivingEntity.updateFallFlyingMovement
    private static final double FALL = -0.08 * 0.25 * 0.9 * (double) 0.98F;

    private final EntitySession entities = new EntitySession(Release.V1_21_11);
    private final WorldSession world = entities.world();

    @Test
    void aGlideGoesOnWithThePullOfTheRocket() {
        assertThat(glide(PULLED).hasOffset()).isFalse();
    }

    @Test
    void butNotFasterThanItPulls() {
        assertThat(glide(PULLED * 2.0).hasOffset()).isTrue();
    }

    private SimulationResult glide(double speed) {
        changeLevel();
        world.receive(entities.add(ROCKET, EntityType.FIREWORK_ROCKET, 0.5, 80.0, 0.5));
        int own = world.player().user().entityId();
        world.receive(entities.data(
                ROCKET, EntityType.FIREWORK_ROCKET, data -> data.set(FireworkRocketEntity.ATTACHED_TO_TARGET, own)));
        world.session().tickEnd();
        world.session().send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(0.5, 80.0 + FALL, 0.5 + speed * DRAG));
            move.rotation(new Rotation(0.0F, 0.0F));
        });
        world.session().tickEnd();
        SimulationResult result = world.player().simulation().result();
        assertThat(result.checked()).isTrue();
        return result;
    }

    private void changeLevel() {
        world.confirmed(() -> {
            world.session().sendToClient(Play.Clientbound.RESPAWN, respawn -> {
                respawn.commonPlayerSpawnInfo(
                        CommonPlayerSpawnInfo.of(DimensionType.OVERWORLD).withDimension(Dimension.THE_NETHER));
                respawn.dataToKeep(Set.of());
            });
            world.session().sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
                teleport.id(1);
                teleport.position(Vector3d.of(0.5, 80.0, 0.5));
                teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
                teleport.rotation(new Rotation(0.0F, 0.0F));
                teleport.relatives(Set.of());
            });
        });
        world.session().send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept.id(1));
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(0.5, 80.0, 0.5));
            move.rotation(new Rotation(0.0F, 0.0F));
        });
        world.confirmed(() -> world.groundChunk(0, 0));
        world.receive(entities.data(
                world.player().user().entityId(),
                EntityType.PLAYER,
                data -> data.set(Entity.SHARED_FLAGS, Set.of(SharedFlag.FALL_FLYING))));
        world.session().tickEnd();
    }
}
