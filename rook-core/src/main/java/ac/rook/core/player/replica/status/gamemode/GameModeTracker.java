/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.gamemode;

import ac.rook.core.player.replica.status.abilities.AbilitiesTracker;
import ac.rook.core.state.SplitState;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.world.state.GameEvent;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;

// reads the player's game mode, set between the ping before the server's packet and the ping after it. A game mode also
// sets the player's abilities, MultiPlayerGameMode.setLocalMode through GameType.updatePlayerAbilities
public final class GameModeTracker {

    private final SplitState<GameMode> gameMode;
    private final AbilitiesTracker abilities;

    public GameModeTracker(SplitState<GameMode> gameMode, AbilitiesTracker abilities) {
        this.gameMode = gameMode;
        this.abilities = abilities;
    }

    // handleLogin and handleRespawn make a new LocalPlayer in the game mode of the packet
    public void spawn(CommonPlayerSpawnInfo spawn, AfterContext context) {
        if (!context.cancelled()) {
            gameMode.set(spawn.gameMode());
            abilities.newPlayer(spawn.gameMode());
        }
    }

    // ClientPacketListener.handleGameEvent
    public void gameEvent(GameEvent packet, AfterContext context) {
        GameMode mode = packet.gameMode();
        if (context.cancelled() || mode == null || !GameEvent.Type.CHANGE_GAME_MODE.equals(packet.event())) {
            return;
        }
        gameMode.set(mode);
        abilities.updatePlayerAbilities(mode);
    }
}
