/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.hud;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.packet.LastPacketsMap;
import ac.rook.core.replay.world.packet.PacketKey;
import ac.rook.protocol.packet.play.Play;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

// Scoreboard, where who joins a team leaves the one before it
public final class RecordedTeams {

    private static final PacketKey PARAMETERS = PacketKey.whole(Play.Clientbound.SET_PLAYER_TEAM);

    @Getter
    private final LastPacketsMap<String> parameters;

    private final Map<String, String> teamByMember;

    RecordedTeams() {
        this(new LastPacketsMap<>(), new HashMap<>());
    }

    private RecordedTeams(LastPacketsMap<String> parameters, Map<String, String> teamByMember) {
        this.parameters = parameters;
        this.teamByMember = teamByMember;
    }

    public Map<String, List<String>> members() {
        Map<String, List<String>> members = new HashMap<>();
        teamByMember.forEach((member, team) ->
                members.computeIfAbsent(team, _ -> new ArrayList<>()).add(member));
        return members;
    }

    long memory() {
        long bytes = parameters.memory();
        for (String member : teamByMember.keySet()) {
            bytes += PacketKey.memory(member);
        }
        return bytes;
    }

    void change(String team, PacketPlace place) {
        parameters.change(team, PARAMETERS, place);
    }

    void join(String team, Collection<String> members) {
        if (parameters.contains(team)) {
            members.forEach(member -> teamByMember.put(member, team));
        }
    }

    void leave(String team, Collection<String> members) {
        members.forEach(member -> teamByMember.remove(member, team));
    }

    void remove(String team) {
        parameters.remove(team);
        teamByMember.values().removeIf(team::equals);
    }

    void clear() {
        parameters.clear();
        teamByMember.clear();
    }

    RecordedTeams copy() {
        return new RecordedTeams(parameters.copy(), new HashMap<>(teamByMember));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RecordedTeams teams
                && teams.parameters.equals(parameters)
                && teams.teamByMember.equals(teamByMember);
    }

    @Override
    public int hashCode() {
        return Objects.hash(parameters, teamByMember);
    }
}
