/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.hud;

import ac.rook.core.replay.world.packet.LastPackets;
import ac.rook.core.replay.world.packet.LastPacketsMap;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.util.Objects;
import java.util.UUID;

// what the server shows on the screen: the scoreboard, the boss bars and the texts of the player list
@Getter
public final class RecordedHud {

    private final LastPacketsMap<String> objectives;

    private final RecordedTeams teams;
    private final LastPacketsMap<UUID> bossBars;
    private final LastPackets playerList;

    @Setter(AccessLevel.PACKAGE)
    private String sidebar = "";

    public RecordedHud() {
        this(new LastPacketsMap<>(), new RecordedTeams(), new LastPacketsMap<>(), new LastPackets());
    }

    private RecordedHud(
            LastPacketsMap<String> objectives,
            RecordedTeams teams,
            LastPacketsMap<UUID> bossBars,
            LastPackets playerList) {
        this.objectives = objectives;
        this.teams = teams;
        this.bossBars = bossBars;
        this.playerList = playerList;
    }

    public void clear() {
        objectives.clear();
        teams.clear();
        bossBars.clear();
        playerList.clear();
        sidebar = "";
    }

    public long memory() {
        return objectives.memory() + teams.memory() + bossBars.memory() + playerList.memory();
    }

    public RecordedHud copy() {
        RecordedHud copy = new RecordedHud(objectives.copy(), teams.copy(), bossBars.copy(), playerList.copy());
        copy.sidebar = sidebar;
        return copy;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RecordedHud hud
                && hud.sidebar.equals(sidebar)
                && hud.objectives.equals(objectives)
                && hud.teams.equals(teams)
                && hud.bossBars.equals(bossBars)
                && hud.playerList.equals(playerList);
    }

    @Override
    public int hashCode() {
        return Objects.hash(sidebar, objectives, teams, bossBars, playerList);
    }
}
