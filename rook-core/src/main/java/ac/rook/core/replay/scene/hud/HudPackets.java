/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.hud;

import ac.rook.core.replay.scene.packet.ViewerUuids;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.hud.BossEvent;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.ResetScore;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetDisplayObjective;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetObjective;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetPlayerTeam;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetScore;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.world.scores.DisplaySlot;

import java.util.List;

// the recorded HUD under other names, since the viewer's client also has what their server sent
final class HudPackets {

    static final PacketTypes<ClientboundPacket> TYPES = PacketTypes.of(
            Play.Clientbound.SET_OBJECTIVE,
            Play.Clientbound.SET_DISPLAY_OBJECTIVE,
            Play.Clientbound.SET_SCORE,
            Play.Clientbound.RESET_SCORE,
            Play.Clientbound.SET_PLAYER_TEAM,
            Play.Clientbound.BOSS_EVENT,
            Play.Clientbound.TAB_LIST);

    private static final String PREFIX = "rook_replay_";
    private static final String OWNER_SUFFIX = "§r"; // shows nothing, and an owner is only in one team

    private HudPackets() {}

    // returns whether the viewer's client gets it
    static boolean rename(ClientboundPacket packet) {
        switch (packet) {
            case SetObjective objective -> objective.objectiveName(name(objective.objectiveName()));
            case SetDisplayObjective display -> {
                display.objectiveName(name(display.objectiveName()));
                return display.slot().equals(DisplaySlot.SIDEBAR);
            }
            case SetScore score -> {
                score.objectiveName(name(score.objectiveName()));
                score.owner(owner(score.owner()));
            }
            case ResetScore reset -> resetScore(reset);
            case SetPlayerTeam team -> team(team);
            case BossEvent bar -> bar.id(ViewerUuids.of(bar.id()));
            default -> {}
        }
        return true;
    }

    static List<String> owners(List<String> recorded) {
        return recorded.stream().map(HudPackets::owner).toList();
    }

    private static void resetScore(ResetScore packet) {
        String objective = packet.objectiveName();
        if (objective != null) {
            packet.objectiveName(name(objective));
        }
        packet.owner(owner(packet.owner()));
    }

    private static void team(SetPlayerTeam packet) {
        packet.name(name(packet.name()));
        List<String> players = packet.players();
        if (players != null) {
            packet.players(owners(players));
        }
    }

    private static String name(String recorded) {
        return recorded.isEmpty() ? recorded : PREFIX + recorded;
    }

    private static String owner(String recorded) {
        return recorded + OWNER_SUFFIX;
    }
}
