/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.hud;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.core.replay.world.hud.RecordedHud;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetDisplayObjective;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetObjective;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetPlayerTeam;
import ac.rook.protocol.packet.play.clientbound.player.list.TabList;
import ac.rook.protocol.world.scores.DisplaySlot;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;

// the recorded HUD for a viewer who has nothing of it, on the replay's thread
public final class HudScene {

    private static final Text EMPTY = Text.literal("");

    private final SceneContext context;

    public HudScene(SceneContext context) {
        this.context = context;
    }

    public List<ClientboundPacket> of(RecordedWorld world) throws IOException {
        RecordedHud hud = world.session().hud();
        List<ClientboundPacket> objectives = new ArrayList<>();
        List<ClientboundPacket> others = new ArrayList<>();
        others.add(emptyPlayerList());
        Map<String, List<String>> members = hud.teams().members();
        for (RecordedPacket packet : context.source().packets(places(hud))) {
            ClientboundPacket decoded = (ClientboundPacket) context.decode(packet, world);
            complete(decoded, members);
            HudPackets.rename(decoded);
            // a client ignores a score ahead of its objective
            (decoded instanceof SetObjective ? objectives : others).add(decoded);
        }
        objectives.addAll(others);
        objectives.add(sidebar(hud));
        return objectives;
    }

    public Optional<ClientboundPacket> of(RecordedPacket packet, RecordedWorld world) {
        if (!HudPackets.TYPES.contains(packet.type())) {
            return Optional.empty();
        }
        ClientboundPacket decoded = (ClientboundPacket) context.decode(packet, world);
        return HudPackets.rename(decoded) ? Optional.of(decoded) : Optional.empty();
    }

    // a change of an objective or a team has all of it but the members of the team
    private static void complete(ClientboundPacket packet, Map<String, List<String>> members) {
        if (packet instanceof SetObjective objective) {
            objective.action(SetObjective.Action.ADD);
        } else if (packet instanceof SetPlayerTeam team) {
            team.action(SetPlayerTeam.Action.ADD);
            team.players(members.getOrDefault(team.name(), List.of()));
        }
    }

    private static SortedSet<PacketPlace> places(RecordedHud hud) {
        SortedSet<PacketPlace> places = new TreeSet<>(hud.objectives().places());
        places.addAll(hud.teams().parameters().places());
        places.addAll(hud.bossBars().places());
        places.addAll(hud.playerList().places());
        return places;
    }

    private ClientboundPacket emptyPlayerList() {
        TabList playerList = context.rookProtocol().packet(Play.Clientbound.TAB_LIST);
        playerList.header(EMPTY);
        playerList.footer(EMPTY);
        return playerList;
    }

    private ClientboundPacket sidebar(RecordedHud hud) {
        SetDisplayObjective display = context.rookProtocol().packet(Play.Clientbound.SET_DISPLAY_OBJECTIVE);
        display.slot(DisplaySlot.SIDEBAR);
        display.objectiveName(hud.sidebar());
        HudPackets.rename(display);
        return display;
    }
}
