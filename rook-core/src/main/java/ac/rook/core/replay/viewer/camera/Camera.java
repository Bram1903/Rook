/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.camera;

import ac.rook.core.replay.scene.camera.SceneCamera;
import ac.rook.core.replay.scene.camera.SceneRange;
import ac.rook.core.replay.scene.view.SceneView;
import ac.rook.core.replay.viewer.client.ViewerClient;
import ac.rook.core.replay.viewer.client.ViewerPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.SetCamera;
import ac.rook.protocol.packet.play.serverbound.player.PlayerInput;
import lombok.Getter;

import java.util.List;
import java.util.Optional;

public final class Camera {

    private final ViewerClient client;
    private final ViewerPosition position;
    private final SceneView view;
    private int playerId;

    @Getter
    private volatile boolean asPlayer;

    public Camera(ViewerClient client, ViewerPosition position, SceneView view) {
        this.client = client;
        this.position = position;
        this.view = view;
    }

    public void onPacket(ServerboundPacket packet) {
        if (asPlayer && packet instanceof PlayerInput keys && keys.input().shift()) {
            switchView();
        }
    }

    public void switchView() {
        asPlayer = !asPlayer;
        if (asPlayer) {
            client.send(lookThrough(playerId));
        } else {
            client.send(List.of(position.teleport(view.range().player()), lookThrough(client.entityId())));
        }
    }

    public void goToPlayer() {
        if (asPlayer) {
            switchView();
        } else {
            client.send(position.teleport(view.range().behindPlayer()));
        }
    }

    public void newScene(SceneCamera camera) {
        playerId = camera.playerId();
    }

    // a new level took the view from the player
    public void sceneLoaded() {
        if (asPlayer) {
            client.send(lookThrough(playerId));
        }
    }

    // the player is spawned again
    public List<ClientboundPacket> afterChange() {
        return asPlayer ? List.of(lookThrough(playerId)) : List.of();
    }

    // the recorded client had no chunks further away
    public void follow() {
        SceneRange range = view.range();
        Optional<Vector3d> viewer = position.current();
        if (!asPlayer && viewer.isPresent() && !range.contains(viewer.get())) {
            client.send(position.teleport(range.behindPlayer()));
        }
    }

    private SetCamera lookThrough(int entityId) {
        SetCamera camera = client.packet(Play.Clientbound.SET_CAMERA);
        camera.entityId(entityId);
        return camera;
    }
}
