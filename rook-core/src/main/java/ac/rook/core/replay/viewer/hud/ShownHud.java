/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.hud;

import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.hud.BossEvent;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetObjective;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetPlayerTeam;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

// what the client has of the recorded HUD. It disconnects on an objective it has already, a member that is not in the
// team it leaves and a change of a boss bar it does not have, which a damaged recording can hold
final class ShownHud {

    private final Set<String> objectives = new HashSet<>();
    private final Set<String> teams = new HashSet<>();
    private final Map<String, String> teamByMember = new HashMap<>();
    private final Set<UUID> bossBars = new HashSet<>();

    // whether the client can take it
    boolean take(ClientboundPacket packet) {
        return switch (packet) {
            case SetObjective objective -> updateObjective(objective);
            case SetPlayerTeam team -> updateTeam(team);
            case BossEvent bar -> updateBossBar(bar);
            default -> true;
        };
    }

    List<ClientboundPacket> removal(RookProtocol rookProtocol) {
        List<ClientboundPacket> packets = new ArrayList<>();
        for (String name : objectives) {
            SetObjective objective = rookProtocol.packet(Play.Clientbound.SET_OBJECTIVE);
            objective.objectiveName(name);
            objective.action(SetObjective.Action.REMOVE);
            packets.add(objective);
        }
        for (String name : teams) {
            SetPlayerTeam team = rookProtocol.packet(Play.Clientbound.SET_PLAYER_TEAM);
            team.name(name);
            team.action(SetPlayerTeam.Action.REMOVE);
            packets.add(team);
        }
        for (UUID id : bossBars) {
            BossEvent bar = rookProtocol.packet(Play.Clientbound.BOSS_EVENT);
            bar.id(id);
            bar.operation(BossEvent.Operation.REMOVE);
            packets.add(bar);
        }
        return packets;
    }

    private boolean updateObjective(SetObjective packet) {
        if (packet.action().equals(SetObjective.Action.ADD)) {
            return objectives.add(packet.objectiveName());
        }
        return packet.action().equals(SetObjective.Action.REMOVE)
                ? objectives.remove(packet.objectiveName())
                : objectives.contains(packet.objectiveName());
    }

    private boolean updateTeam(SetPlayerTeam packet) {
        String team = packet.name();
        SetPlayerTeam.Action action = packet.action();
        if (action.equals(SetPlayerTeam.Action.ADD)) {
            teams.add(team);
        }
        if (!teams.contains(team)) {
            return false;
        }
        if (action.equals(SetPlayerTeam.Action.REMOVE)) {
            teams.remove(team);
            teamByMember.values().removeIf(team::equals);
        } else if (action.equals(SetPlayerTeam.Action.LEAVE)) {
            return leave(team, packet.players());
        } else if (!action.equals(SetPlayerTeam.Action.CHANGE)) {
            packet.players().forEach(member -> teamByMember.put(member, team));
        }
        return true;
    }

    private boolean leave(String team, Collection<String> members) {
        boolean allIn = members.stream().allMatch(member -> team.equals(teamByMember.get(member)));
        if (allIn) {
            members.forEach(teamByMember::remove);
        }
        return allIn;
    }

    private boolean updateBossBar(BossEvent packet) {
        if (packet.operation().equals(BossEvent.Operation.ADD)) {
            bossBars.add(packet.id());
            return true;
        }
        return packet.operation().equals(BossEvent.Operation.REMOVE)
                ? bossBars.remove(packet.id())
                : bossBars.contains(packet.id());
    }
}
