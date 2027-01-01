/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.input;

import ac.rook.core.state.SplitState;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.player.login.Respawn;
import ac.rook.protocol.packet.play.serverbound.player.PlayerInput;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.input.Input;

public final class InputTracker {

    private final Keys keys;
    private final SplitState<Input> lastSent;
    private final boolean keepsInput;

    public InputTracker(Keys keys, Protocol protocol) {
        this.keys = keys;
        this.lastSent = keys.lastSent();
        this.keepsInput = protocol.isAtLeast(Release.V1_21_6);
    }

    public void playerInput(PlayerInput packet) {
        keys.inputSent(lastSent.is(packet.input()));
        lastSent.setByClient(packet.input());
    }

    public void tickEnd() {
        keys.tickEnd();
    }

    public void login(AfterContext context) {
        if (!context.cancelled()) {
            lastSent.set(Input.EMPTY);
        }
    }

    public void respawn(Respawn packet, AfterContext context) {
        if (context.cancelled() || keepsInput(packet)) {
            return;
        }
        lastSent.set(Input.EMPTY);
    }

    private boolean keepsInput(Respawn packet) {
        return keepsInput && packet.dataToKeep().contains(Respawn.DataToKeep.KEEP_ENTITY_DATA);
    }
}
