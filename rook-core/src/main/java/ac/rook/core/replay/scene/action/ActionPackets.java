/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action;

import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.update.PacketQueue;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockDestruction;
import ac.rook.protocol.packet.play.clientbound.world.effect.LevelEvent;
import ac.rook.protocol.packet.play.clientbound.world.effect.LevelParticles;
import ac.rook.protocol.packet.play.clientbound.world.effect.Sound;
import ac.rook.protocol.packet.play.clientbound.world.effect.SoundEntity;
import ac.rook.protocol.world.particle.Particle;
import ac.rook.protocol.world.particle.ParticleType;
import ac.rook.protocol.world.sound.SoundEvent;
import ac.rook.protocol.world.sound.SoundSource;
import lombok.Getter;

import java.util.concurrent.ThreadLocalRandom;

// what a server sends everybody but the player who caused it
public final class ActionPackets {

    public static final int NO_CRACKS = -1; // LevelRenderer.destroyBlockProgress removes below 0

    private static final Vector3f UP = new Vector3f(0.0F, 1.0F, 0.0F);

    private final SceneContext context;
    private final RecordedWorld world;
    private final PacketQueue queue;

    @Getter
    private final ActionSwings swings;

    public ActionPackets(SceneContext context, RecordedWorld world, PacketQueue queue) {
        this.context = context;
        this.world = world;
        this.queue = queue;
        this.swings = new ActionSwings(context, world, queue);
    }

    public void atPlayer(SoundEvent sound, float volume, float pitch) {
        world.playerPosition().ifPresent(player -> at(player.vector(), SoundSource.PLAYERS, sound, volume, pitch));
    }

    public void byPlayer(SoundSource source, SoundEvent sound) {
        world.playerPosition().ifPresent(player -> at(player.vector(), source, sound, 1.0F, 1.0F));
    }

    public void at(Vector3d position, SoundSource source, SoundEvent sound, float volume, float pitch) {
        Sound packet = context.rookProtocol().packet(Play.Clientbound.SOUND);
        packet.sound(sound);
        packet.source(source);
        packet.position(position);
        packet.volume(volume);
        packet.pitch(pitch);
        packet.seed(ThreadLocalRandom.current().nextLong());
        queue.add(packet);
    }

    public void at(BlockPosition block, SoundEvent sound, float volume, float pitch) {
        at(block.center(), SoundSource.BLOCKS, sound, volume, pitch);
    }

    public void onEntity(int entityId, SoundSource source, SoundEvent sound, float volume) {
        SoundEntity packet = context.rookProtocol().packet(Play.Clientbound.SOUND_ENTITY);
        packet.sound(sound);
        packet.source(source);
        packet.entityId(context.entityIds().applyAsInt(entityId));
        packet.volume(volume);
        packet.pitch(1.0F);
        packet.seed(ThreadLocalRandom.current().nextLong());
        queue.add(packet);
    }

    public void rising(ParticleType particle, Vector3d from, float speed, boolean alwaysShow) {
        LevelParticles packet = context.rookProtocol().packet(Play.Clientbound.LEVEL_PARTICLES);
        packet.particle(Particle.of(particle));
        packet.overrideLimiter(alwaysShow);
        packet.alwaysShow(alwaysShow);
        packet.position(from);
        packet.distance(UP);
        packet.maxSpeed(new Vector3f(speed, speed, speed));
        packet.count(0);
        queue.add(packet);
    }

    // from 0 to 9, or NO_CRACKS
    public void cracks(BlockPosition block, int progress) {
        BlockDestruction packet = context.rookProtocol().packet(Play.Clientbound.BLOCK_DESTRUCTION);
        packet.entityId(context.entityIds().applyAsInt(world.player().id()));
        packet.position(block);
        packet.progress(progress);
        queue.add(packet);
    }

    public void event(LevelEvent.Type event, BlockPosition block, int data) {
        LevelEvent packet = context.rookProtocol().packet(Play.Clientbound.LEVEL_EVENT);
        packet.event(event);
        packet.position(block);
        packet.data(data);
        packet.globalEvent(false);
        queue.add(packet);
    }
}
