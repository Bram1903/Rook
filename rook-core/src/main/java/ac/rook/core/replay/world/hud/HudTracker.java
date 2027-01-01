/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.hud;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.packet.LastPackets;
import ac.rook.core.replay.world.packet.PacketKey;
import ac.rook.core.replay.world.packet.PacketListeners;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.hud.BossEvent;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetPlayerTeam;
import ac.rook.protocol.packet.play.clientbound.player.list.TabList;

public final class HudTracker {

    private final RecordedHud hud;

    public HudTracker(RecordedHud hud) {
        this.hud = hud;
    }

    public void listen(PacketListeners listeners) {
        new ObjectiveTracker(hud).listen(listeners);
        listeners.listen(Play.Clientbound.SET_PLAYER_TEAM, this::setPlayerTeam);
        listeners.listen(Play.Clientbound.BOSS_EVENT, this::bossEvent);
        listeners.listen(Play.Clientbound.TAB_LIST, this::tabList);
    }

    private void setPlayerTeam(SetPlayerTeam packet, PacketPlace place) {
        RecordedTeams teams = hud.teams();
        String team = packet.name();
        SetPlayerTeam.Action action = packet.action();
        if (action.equals(SetPlayerTeam.Action.REMOVE)) {
            teams.remove(team);
        } else if (action.equals(SetPlayerTeam.Action.LEAVE)) {
            teams.leave(team, packet.players());
        } else if (action.equals(SetPlayerTeam.Action.JOIN)) {
            teams.join(team, packet.players());
        } else if (action.equals(SetPlayerTeam.Action.CHANGE)) {
            teams.change(team, place);
        } else {
            teams.parameters().putIfAbsent(team, new LastPackets());
            teams.change(team, place);
            teams.join(team, packet.players());
        }
    }

    // BossHealthOverlay.update
    private void bossEvent(BossEvent packet, PacketPlace place) {
        BossEvent.Operation operation = packet.operation();
        PacketKey key = new PacketKey(packet.type(), operation);
        if (operation.equals(BossEvent.Operation.REMOVE)) {
            hud.bossBars().remove(packet.id());
        } else {
            if (operation.equals(BossEvent.Operation.ADD)) {
                hud.bossBars().put(packet.id(), new LastPackets());
            }
            hud.bossBars().change(packet.id(), key, place);
        }
    }

    private void tabList(TabList packet, PacketPlace place) {
        hud.playerList().set(packet.type(), place);
    }
}
