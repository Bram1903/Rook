/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.hurt;

import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.action.ActionPackets;
import ac.rook.core.replay.scene.action.Sounds;
import ac.rook.core.replay.scene.player.RecordedPlayer;
import ac.rook.core.replay.scene.update.ScenePart;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.core.replay.world.entity.move.EntityPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.world.state.GameEvent;
import ac.rook.protocol.world.sound.SoundSource;

// AbstractArrow.onHitEntity sends a sound to the player who shot, and to nobody else
public final class ArrowHits implements ScenePart {

    private static final float VOLUME = 0.18F;
    private static final float PITCH = 0.45F;

    private final SceneContext context;
    private final RecordedWorld world;
    private final ActionPackets packets;

    public ArrowHits(SceneContext context, RecordedWorld world, ActionPackets packets) {
        this.context = context;
        this.world = world;
        this.packets = packets;
    }

    @Override
    public void onPacket(RecordedPacket packet) {
        if (packet.type().equals(Play.Clientbound.GAME_EVENT)
                && context.decode(packet, world) instanceof GameEvent event
                && GameEvent.Type.PLAY_ARROW_HIT_SOUND.equals(event.event())) {
            world.playerPosition().ifPresent(this::play);
        }
    }

    private void play(EntityPosition player) {
        Vector3d eye = Vector3d.of(player.x(), player.y() + RecordedPlayer.EYE_HEIGHT, player.z());
        packets.at(eye, SoundSource.PLAYERS, Sounds.named("entity.arrow.hit_player"), VOLUME, PITCH);
    }
}
