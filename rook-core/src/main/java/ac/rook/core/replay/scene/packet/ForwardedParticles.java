/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.packet;

import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.update.PacketQueue;
import ac.rook.core.replay.scene.update.ScenePart;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.clientbound.world.effect.Explode;
import ac.rook.protocol.packet.play.clientbound.world.effect.LevelParticles;

// a client adds the particles of a packet one by one, and billions of a crafted recording would freeze it
public final class ForwardedParticles implements ScenePart {

    private static final int MAX_PARTICLES = 16_384; // ParticleGroup.MAX_PARTICLES
    private static final int MAX_BLOCKS = 512; // ClientExplosionTracker.MAX_PARTICLES_PER_TICK

    private final ViewerPackets viewerPackets;
    private final PacketQueue queue;
    private int left = MAX_PARTICLES;

    public ForwardedParticles(ViewerPackets viewerPackets, PacketQueue queue) {
        this.viewerPackets = viewerPackets;
        this.queue = queue;
    }

    @Override
    public void onPacket(RecordedPacket packet) {
        if (left > 0 && ViewerPacketTypes.PARTICLES.contains(packet.type())) {
            viewerPackets.decode(packet).flatMap(viewerPackets::of).ifPresent(this::add);
        }
    }

    @Override
    public void update() {
        left = MAX_PARTICLES;
    }

    private void add(ClientboundPacket packet) {
        left--;
        if (packet instanceof LevelParticles particles) {
            limit(particles);
        } else if (packet instanceof Explode explode && explode.blockCount() > MAX_BLOCKS) {
            explode.blockCount(MAX_BLOCKS);
        }
        queue.add(packet);
    }

    // a count of 0 is one particle too
    private void limit(LevelParticles particles) {
        int extra = particles.count() - 1;
        if (extra > left) {
            extra = left;
            particles.count(1 + extra);
        }
        left -= Math.max(0, extra);
    }
}
