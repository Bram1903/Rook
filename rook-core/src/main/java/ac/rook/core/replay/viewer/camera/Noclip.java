/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.camera;

import ac.rook.core.replay.scene.camera.ViewerPath;
import ac.rook.core.replay.scene.view.ShownReplay;
import ac.rook.core.replay.viewer.client.ViewerClient;
import ac.rook.core.replay.viewer.client.ViewerMovement;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Executor;

// Player.tick: a client flies through blocks while its own entry in the player list is a spectator's. A spectator
// cannot select a slot, so the viewer is one only while a block is in the way
public final class Noclip {

    private final ViewerClient client;
    private final ViewerMovement movement;
    private final ShownReplay replay;
    private final Executor executor;
    private @Nullable GameMode shown;
    private boolean searching;

    public Noclip(ViewerClient client, ViewerMovement movement, ShownReplay replay, Executor executor) {
        this.client = client;
        this.movement = movement;
        this.replay = replay;
        this.executor = executor;
    }

    public void tickEnd() {
        Optional<ViewerPath> flight = movement.flight();
        if (flight.isPresent()) {
            findWall(flight.get());
        } else if (!client.flying()) {
            show(GameMode.ADVENTURE);
        }
    }

    private void findWall(ViewerPath path) {
        if (!searching) {
            searching = true;
            replay.blocks(path).whenCompleteAsync((blocked, _) -> found(Boolean.TRUE.equals(blocked)), executor);
        }
    }

    private void found(boolean blocked) {
        searching = false;
        show(blocked && client.flying() ? GameMode.SPECTATOR : GameMode.ADVENTURE);
    }

    private void show(GameMode mode) {
        if (mode.equals(shown)) {
            return;
        }
        shown = mode;
        PlayerInfoUpdate update = client.packet(Play.Clientbound.PLAYER_INFO_UPDATE);
        update.actions(Set.of(PlayerInfoUpdate.Action.UPDATE_GAME_MODE));
        update.entries(List.of(PlayerInfoUpdate.Entry.of(client.uniqueId()).withGameMode(mode)));
        client.send(update);
    }
}
