/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.client;

import ac.rook.core.replay.scene.camera.ViewerPath;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.serverbound.player.PlayerInput;
import ac.rook.protocol.packet.play.serverbound.player.ServerboundPlayerAbilities;
import ac.rook.protocol.world.entity.player.input.Input;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

public final class ViewerMovement {

    private final ViewerClient client;
    private final ViewerPosition position;
    private Input keys = Input.EMPTY;
    private @Nullable Vector3d previous;

    public ViewerMovement(ViewerClient client, ViewerPosition position) {
        this.client = client;
        this.position = position;
    }

    public void onPacket(ServerboundPacket packet) {
        switch (packet) {
            case ServerboundPlayerAbilities abilities -> client.flying(abilities.flying());
            case PlayerInput input -> keys = input.input();
            default -> {}
        }
    }

    // LocalPlayer.lastSentInput of a new player is empty
    public void newLevel() {
        keys = Input.EMPTY;
    }

    // of the tick that ended, empty where they stand or their client is on its way to a teleport
    public Optional<ViewerPath> flight() {
        Vector3d from = previous;
        previous = position.current().orElse(null);
        if (previous == null || !client.flying()) {
            return Optional.empty();
        }
        Vector3d step = from == null
                ? Vector3d.of(0.0, 0.0, 0.0)
                : Vector3d.of(previous.x() - from.x(), previous.y() - from.y(), previous.z() - from.z());
        return Optional.of(new ViewerPath(previous, step, moves()));
    }

    private boolean moves() {
        return keys.forward() || keys.backward() || keys.left() || keys.right() || keys.jump() || keys.shift();
    }
}
