/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.info;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoRemove;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

// ClientPacketListener.playerInfoMap
public final class PlayerInfos {

    private final Transactions transactions;
    private final UUID ownId;
    private final Map<UUID, PlayerInfo> infos = new HashMap<>();
    private final SplitState<Boolean> spectator;
    private @Nullable PlayerInfo own;

    public PlayerInfos(Transactions transactions, UUID ownId) {
        this.transactions = transactions;
        this.ownId = ownId;
        this.spectator = transactions.splitState(false);
    }

    public void login(AfterContext context) {
        if (!context.cancelled()) {
            infos.clear();
            newPlayer();
        }
    }

    public void respawn(AfterContext context) {
        if (!context.cancelled()) {
            newPlayer();
        }
    }

    private void newPlayer() {
        own = null;
        updateOwn();
    }

    public void playerInfoUpdate(PlayerInfoUpdate packet, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        boolean adds = packet.actions().contains(PlayerInfoUpdate.Action.ADD_PLAYER);
        boolean setsGameMode = packet.actions().contains(PlayerInfoUpdate.Action.UPDATE_GAME_MODE);
        if (!adds && !setsGameMode) {
            return;
        }
        packet.forEachPlayer((id, name, gameMode) -> {
            if (adds) {
                infos.computeIfAbsent(id, _ -> new PlayerInfo(name == null ? "" : name));
            }
            if (gameMode != null) {
                updateGameMode(id, gameMode);
            }
        });
        updateOwn();
    }

    private void updateGameMode(UUID id, GameMode mode) {
        PlayerInfo info = infos.get(id);
        if (info != null) {
            info.updateGameMode(mode, transactions);
        }
    }

    public void playerInfoRemove(PlayerInfoRemove packet, AfterContext context) {
        if (!context.cancelled()) {
            packet.profileIds().forEach(infos::remove);
        }
    }

    // null for a player the client has no entry of
    public @Nullable PlayerInfo find(UUID id) {
        return infos.get(id);
    }

    public boolean spectating(UUID id) {
        PlayerInfo info = infos.get(id);
        return info != null && info.newestSpectator();
    }

    // Player.isSpectator of the player itself
    public TriState spectator() {
        return spectator.is(true);
    }

    public boolean newestSpectator() {
        return spectator.newest();
    }

    private void updateOwn() {
        if (own == null) {
            own = find(ownId);
        }
        boolean spectating = own != null && own.newestSpectator();
        if (spectating != spectator.newest()) {
            spectator.set(spectating);
        }
    }
}
