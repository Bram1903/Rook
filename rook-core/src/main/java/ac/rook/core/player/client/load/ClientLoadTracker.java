/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.load;

import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.movement.teleport.Teleports;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.world.state.GameEvent;

public final class ClientLoadTracker {

    private final ClientLoad load;
    private final Transactions transactions;
    private final ClientTicks ticks;
    private final Teleports teleports;
    private long teleportsBefore; // those sent ahead of the newest login or respawn the client may have
    private int pendingPlayers; // logins and respawns the client may have, not confirmed

    public ClientLoadTracker(ClientLoad load, Transactions transactions, ClientTicks ticks, Teleports teleports) {
        this.load = load;
        this.transactions = transactions;
        this.ticks = ticks;
        this.teleports = teleports;
    }

    public void login(AfterContext context) {
        newPlayer(context, false);
    }

    public void respawn(AfterContext context) {
        newPlayer(context, true);
    }

    // LevelLoadTracker.loadingPacketsReceived
    public void gameEvent(GameEvent packet, AfterContext context) {
        if (!context.cancelled() && GameEvent.Type.LEVEL_CHUNKS_LOAD_START.equals(packet.event())) {
            transactions.queueToPrePing(() -> load.chunksLoadStarted(true));
        }
    }

    // ClientPacketListener.handleOpenScreen and handleContainerClose, which replace the loading screen
    public void screenReplaced(AfterContext context) {
        if (!context.cancelled()) {
            transactions.queueToPrePing(load::closeScreen);
        }
    }

    // ClientPacketListener.notifyPlayerLoaded sends it only where a login or respawn came before it
    public void playerLoaded() {
        load.playerLoaded();
        if (load.playerLoadedSent().confirmed()) {
            load.playerLoadedSent().confirmByClient();
        }
        load.playerLoadedSent().setByClient(true);
    }

    // whether a PLAYER_LOADED now is of the one player the client has not confirmed
    public boolean confirmsPlayer() {
        boolean placed = teleports.accepted() > teleportsBefore;
        return pendingPlayers == 1 && (placed || load.playerLoadedSent().confirmed());
    }

    // LocalPlayer.tick sends a move only once the client has loaded, so its move counts as PLAYER_LOADED too
    public void tickEnd(boolean moved) {
        if (moved && load.loadedUnsent()) {
            load.playerLoadedSent().setByClient(true);
        }
    }

    private void newPlayer(AfterContext context, boolean respawned) {
        if (context.cancelled()) {
            return;
        }
        load.respawned(respawned);
        long sent = teleports.sent();
        load.playerLoadedSent().set(false);
        transactions.queueToPrePing(() -> {
            pendingPlayers++;
            teleportsBefore = sent;
        });
        transactions.queueToPostPing(() -> pendingPlayers--);
        transactions.queueToPrePing(() -> load.newPlayerTick(ticks.count()));
    }
}
