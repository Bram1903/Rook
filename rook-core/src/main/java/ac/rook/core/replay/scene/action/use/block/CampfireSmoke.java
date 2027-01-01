/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.use.block;

import ac.rook.core.replay.scene.action.ActionPackets;
import ac.rook.core.replay.scene.action.Sounds;
import ac.rook.core.replay.scene.action.use.block.change.BlockChange;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.block.property.BlockProperty;
import ac.rook.protocol.world.particle.ParticleType;

// CampfireBlock.douse and makeParticles, which run on the client of the player who put it out
final class CampfireSmoke {

    private static final int PUFFS = 20;

    private final ActionPackets packets;

    CampfireSmoke(ActionPackets packets) {
        this.packets = packets;
    }

    void show(BlockChange change) {
        if (!change.nameBefore().endsWith("campfire") || !change.turned(BlockProperty.LIT, false)) {
            return;
        }
        boolean signal = Boolean.TRUE.equals(change.before().get(BlockProperty.SIGNAL_FIRE));
        ParticleType smoke = signal ? ParticleType.CAMPFIRE_SIGNAL_SMOKE : ParticleType.CAMPFIRE_COSY_SMOKE;
        for (int puff = 0; puff < PUFFS; puff++) {
            float height = Sounds.between(0.0F, 1.0F) + Sounds.between(0.0F, 1.0F);
            packets.rising(smoke, around(change.position(), 1.0F / 3.0F, height), 0.07F, true);
            packets.rising(ParticleType.SMOKE, around(change.position(), 0.25F, 0.4F), 0.005F, false);
        }
    }

    private static Vector3d around(BlockPosition block, float spread, float height) {
        return Vector3d.of(
                block.x() + 0.5 + Sounds.between(-spread, spread),
                block.y() + height,
                block.z() + 0.5 + Sounds.between(-spread, spread));
    }
}
