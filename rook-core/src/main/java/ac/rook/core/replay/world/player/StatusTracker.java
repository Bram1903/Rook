/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.player;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.packet.PacketListeners;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.SetHealth;
import ac.rook.protocol.packet.play.clientbound.world.state.TickingState;

public final class StatusTracker {

    private final LocalPlayer player;

    public StatusTracker(LocalPlayer player) {
        this.player = player;
    }

    public void listen(PacketListeners listeners) {
        listeners.listen(Play.Clientbound.SET_HEALTH, this::setHealth);
        listeners.listen(Play.Clientbound.TICKING_STATE, this::tickingState);
    }

    private void setHealth(SetHealth packet, PacketPlace place) {
        player.packets().set(packet.type(), place);
    }

    // it is also sent as the server freezes or lets a client step
    private void tickingState(TickingState packet, PacketPlace place) {
        if (packet.tickRate() != player.tickRate()) {
            player.tickRate(packet.tickRate());
            player.packets().set(packet.type(), place);
        }
    }
}
