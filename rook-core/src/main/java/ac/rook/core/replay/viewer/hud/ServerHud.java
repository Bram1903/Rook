/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.hud;

import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetDisplayObjective;
import ac.rook.protocol.packet.play.clientbound.player.list.TabList;
import ac.rook.protocol.world.scores.DisplaySlot;

import java.util.List;

// the part of the server's HUD that a replay covers. A server sends it once, so it is stored from the login on. On the
// thread of the connection
public final class ServerHud {

    private static final Text EMPTY = Text.literal("");

    private final RookProtocol rookProtocol;
    // the last objective in the sidebar, empty for none. A client also empties it once that objective is removed
    private String sidebar = "";
    private Text header = EMPTY;
    private Text footer = EMPTY;
    private boolean covered;

    public ServerHud(RookProtocol rookProtocol) {
        this.rookProtocol = rookProtocol;
    }

    // returns whether the client gets it now
    public boolean onPacket(ClientboundPacket packet) {
        return switch (packet) {
            case SetDisplayObjective display
            when display.slot().equals(DisplaySlot.SIDEBAR) -> {
                sidebar = display.objectiveName();
                yield !covered;
            }
            case TabList texts -> {
                header = texts.header();
                footer = texts.footer();
                yield !covered;
            }
            default -> true;
        };
    }

    // a client that logs in has nothing of it
    public void clear() {
        sidebar = "";
        header = EMPTY;
        footer = EMPTY;
        covered = false;
    }

    void cover() {
        covered = true;
    }

    List<ClientboundPacket> uncover() {
        covered = false;
        SetDisplayObjective display = rookProtocol.packet(Play.Clientbound.SET_DISPLAY_OBJECTIVE);
        display.slot(DisplaySlot.SIDEBAR);
        display.objectiveName(sidebar);
        return List.of(display, playerList());
    }

    private TabList playerList() {
        TabList texts = rookProtocol.packet(Play.Clientbound.TAB_LIST);
        texts.header(header);
        texts.footer(footer);
        return texts;
    }
}
