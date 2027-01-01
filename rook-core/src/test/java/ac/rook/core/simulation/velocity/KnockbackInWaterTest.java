/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.velocity;

import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.particle.Particle;
import ac.rook.protocol.world.particle.ParticleType;
import ac.rook.protocol.world.sound.SoundEvent;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// LivingEntity.checkFallDamage pushes who fell into flowing water behind the move, still ahead of a knockback
class KnockbackInWaterTest {

    private static final double ABOVE = 65.1;
    private static final double THROWN = -0.3;
    private static final double SURFACE = 64.0 + (double) (8.0F / 9.0F); // FlowingFluid.getOwnHeight
    private static final double ENTRY_PUSH = 0.0045000000000000005 * (double) 0.91F; // what the air leaves of it
    private static final Vector3d KNOCKBACK = Vector3d.of(0.3, 0.5, 0.0);

    private final WorldSession world = new WorldSession(Release.V1_21_8);

    @Test
    void aKnockbackAddsToThePushOfTheEntry() {
        assertThat(knockBack(ENTRY_PUSH).hasOffset()).isFalse();
    }

    @Test
    void butToNoMore() {
        assertThat(knockBack(ENTRY_PUSH * 2.0).hasOffset()).isTrue();
    }

    private SimulationResult knockBack(double pushed) {
        world.confirmed(() -> world.groundChunk(0, 0));
        world.confirmed(() -> {
            world.block(5, 63, 4, BlockType.WATER);
            world.block(4, 64, 4, BlockType.WATER); // which flows down to the other
        });
        world.session().send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        move(4.5, ABOVE);
        move(4.5, ABOVE);
        world.confirmed(() -> world.session().sendToClient(Play.Clientbound.SET_ENTITY_MOTION, packet -> {
            packet.entityId(world.player().user().entityId());
            packet.motion(Vector3d.of(0.0, THROWN, 0.0));
        }));
        double y = ABOVE + THROWN;
        move(4.5, y);
        world.confirmed(() -> world.session().sendToClient(Play.Clientbound.EXPLODE, explode -> {
            explode.position(Vector3d.of(0.0, 64.0, 4.5));
            explode.playerKnockback(KNOCKBACK);
            explode.explosionParticle(Particle.of(ParticleType.EXPLOSION));
            explode.explosionSound(SoundEvent.ITEM_SHEARS_SNIP);
        }));
        double basePush = 0.014 * (SURFACE - y);
        double falling = (THROWN - 0.08) * (double) 0.98F;
        move(4.5 + KNOCKBACK.x() + pushed + basePush, y + falling + KNOCKBACK.y());
        SimulationResult result = world.player().simulation().result();
        assertThat(result.checked()).isTrue();
        return result;
    }

    private void move(double x, double y) {
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> move.position(Vector3d.of(x, y, 4.5)));
        world.session().tickEnd();
    }
}
