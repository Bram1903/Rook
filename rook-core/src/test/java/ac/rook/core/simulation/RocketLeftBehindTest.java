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
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.field.entity.Entity;
import ac.rook.protocol.world.entity.data.field.entity.SharedFlag;
import ac.rook.protocol.world.entity.data.field.projectile.FireworkRocketEntity;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// ClientLevel.unload ends the ticks of a rocket that still is where the player was ahead of a teleport
class RocketLeftBehindTest {

    private static final int ROCKET = 7;
    private static final Vector3d START = Vector3d.of(0.5, 80.0, 0.5);
    private static final Vector3d PEARL = Vector3d.of(40.5, 80.0, 0.5);

    private final EntitySession entities = new EntitySession(Release.V1_21_11);
    private final WorldSession world = entities.world();

    private double x;
    private double y;
    private double z;
    private double motionY;
    private double motionZ;

    @Test
    void aRocketInAnUnloadedChunkPullsNoMore() {
        glideWithRocket();
        teleport(PEARL, () -> world.forget(0, 0));
        glide();
        assertThat(glide().hasOffset()).isFalse();
    }

    @Test
    void aRocketInALoadedChunkPulls() {
        glideWithRocket();
        teleport(PEARL, () -> {});
        glide();
        assertThat(glide().hasOffset()).isTrue();
    }

    private void glideWithRocket() {
        world.confirmed(() -> {
            world.groundChunk(0, 0);
            world.groundChunk(2, 0);
        });
        teleport(START, () -> {});
        int own = world.player().user().entityId();
        world.receive(entities.data(
                own, EntityType.PLAYER, data -> data.set(Entity.SHARED_FLAGS, Set.of(SharedFlag.FALL_FLYING))));
        glide();
        world.receive(entities.add(ROCKET, EntityType.FIREWORK_ROCKET, START.x(), START.y(), START.z()));
        world.receive(entities.data(
                ROCKET, EntityType.FIREWORK_ROCKET, data -> data.set(FireworkRocketEntity.ATTACHED_TO_TARGET, own)));
        glide();
    }

    private void teleport(Vector3d to, Runnable sentBehind) {
        world.confirmed(() -> {
            world.session().sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
                teleport.id(1);
                teleport.position(to);
                teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
                teleport.rotation(new Rotation(0.0F, 0.0F));
                teleport.relatives(Set.of());
            });
            sentBehind.run();
        });
        world.session().send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept.id(1));
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(to);
            move.rotation(new Rotation(0.0F, 0.0F));
        });
        x = to.x();
        y = to.y();
        z = to.z();
        motionY = 0.0;
        motionZ = 0.0;
    }

    // LivingEntity.updateFallFlyingMovement, straight ahead
    private SimulationResult glide() {
        double fall = motionY - 0.08 * 0.25;
        double lift = fall * -0.1;
        motionY = (fall + lift) * 0.98F;
        motionZ = (motionZ + lift) * 0.99F;
        y += motionY;
        z += motionZ;
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> move.position(Vector3d.of(x, y, z)));
        world.session().tickEnd();
        SimulationResult result = world.player().simulation().result();
        assertThat(result.checked()).isTrue();
        return result;
    }
}
