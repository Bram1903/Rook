/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.stage;

import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.event.packet.context.ListenContext;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.clientbound.player.move.PlayerPosition;
import ac.rook.protocol.packet.play.serverbound.move.AcceptTeleportation;
import ac.rook.protocol.packet.play.serverbound.player.state.ClientTickEnd;

// what a viewer's packets do while they come in, watch or go back, on the thread of their connection
public interface ViewerStage {

    default void start() {}

    default void leave() {}

    default void stopEntering() {}

    default void switchView() {}

    default void goToPlayer() {}

    // on any thread
    default boolean asPlayer() {
        return false;
    }

    default void toClient(ClientboundPacket packet, ListenContext context) {}

    default void teleported(PlayerPosition packet, AfterContext context) {}

    default void toServer(ServerboundPacket packet, ListenContext context) {}

    default void acceptTeleportation(AcceptTeleportation packet, ListenContext context) {}

    default void chunkBatchReceived() {}

    default void tickEnd() {}

    default void pong(ListenContext context) {}

    // the end of a tick passes, since another anticheat times out a client of which no tick ends
    static void stop(ServerboundPacket packet, ListenContext context) {
        if (!(packet instanceof ClientTickEnd)) {
            context.cancel();
        }
    }
}
