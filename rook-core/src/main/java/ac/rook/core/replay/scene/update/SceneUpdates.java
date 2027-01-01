/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.update;

import ac.rook.core.replay.playback.PlaybackSpeed;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.action.PlayerActions;
import ac.rook.core.replay.scene.packet.ForwardedPackets;
import ac.rook.core.replay.scene.packet.ForwardedParticles;
import ac.rook.core.replay.scene.packet.ViewerPacketTypes;
import ac.rook.core.replay.scene.packet.ViewerPackets;
import ac.rook.core.replay.scene.player.PlayerEquipment;
import ac.rook.core.replay.scene.player.PlayerSwings;
import ac.rook.core.replay.scene.player.RecordedPlayer;
import ac.rook.core.replay.scene.position.PlayerFollower;
import ac.rook.core.replay.scene.position.PositionSync;
import ac.rook.core.replay.scene.position.VehicleFollower;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.packet.ClientboundPacket;

import java.util.List;

public final class SceneUpdates {

    private final PacketQueue queue = new PacketQueue();
    private final LevelSwitch levelSwitch;
    private final List<ScenePart> parts;
    private final List<ScenePart> moments;
    private final PlayerActions actions;

    public SceneUpdates(SceneContext context, RecordedWorld world) {
        ViewerPackets viewerPackets = new ViewerPackets(context, world);
        RecordedPlayer player = new RecordedPlayer(context, world);

        this.levelSwitch = new LevelSwitch(world);
        this.parts = List.of(
                new ForwardedPackets(ViewerPacketTypes.STATE, viewerPackets, queue),
                new PlayerSwings(context, world, player, queue),
                new VehicleFollower(world, new PositionSync(context), queue),
                new PlayerFollower(player, queue),
                new PlayerEquipment(player, world.player().inventory(), queue));
        this.moments = List.of(
                new ForwardedPackets(ViewerPacketTypes.MOMENTS, viewerPackets, queue),
                new ForwardedParticles(viewerPackets, queue));
        this.actions = new PlayerActions(context, world);
    }

    public void onPacket(RecordedPacket packet, PlaybackSpeed speed) {
        levelSwitch.onPacket(packet);
        if (levelSwitch.switched()) {
            return;
        }
        parts.forEach(part -> part.onPacket(packet));
        actions.onPacket(packet);
        if (!speed.fast()) {
            moments.forEach(part -> part.onPacket(packet));
        }
    }

    public List<ClientboundPacket> take(PlaybackSpeed speed) {
        parts.forEach(ScenePart::update);
        // at a fast speed the actions go on without a sound
        List<ClientboundPacket> sounds = actions.take();
        if (!speed.fast()) {
            moments.forEach(ScenePart::update);
            queue.addAll(sounds);
        }
        return queue.take();
    }

    public boolean over() {
        return levelSwitch.switched();
    }

    public boolean nextSceneReady() {
        return levelSwitch.playerPlaced();
    }
}
