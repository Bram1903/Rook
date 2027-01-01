/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.home;

import ac.rook.api.user.RookUser;
import ac.rook.api.user.RookUsers;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.request.RecordingRequests;
import ac.rook.plugin.recording.saved.RecordedPlayer;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import ac.rook.plugin.staff.gui.player.list.PlayerRows;
import ac.rook.plugin.staff.gui.player.list.PlayersGui;
import ac.rook.plugin.staff.gui.player.profile.ProfileGui;
import ac.rook.plugin.staff.gui.record.RecordGui;
import ac.rook.plugin.staff.gui.recordings.RecordedPlayersGui;
import ac.rook.plugin.staff.gui.recordings.RecordingActions;
import ac.rook.plugin.staff.gui.recordings.RecordingGui;
import ac.rook.plugin.staff.gui.recordings.RecordingsGui;
import ac.rook.plugin.staff.gui.view.Gui;
import ac.rook.plugin.update.AvailableUpdate;
import org.bukkit.Server;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.function.LongSupplier;

// creates every GUI with what it needs
public final class RookGuis {

    private final RookUsers users;
    private final PlayerRows rows;
    private final AlertViewers viewers;
    private final RecordingRequests requests;
    private final RecordingActions recordings;
    private final AvailableUpdate update;
    private final Server server;
    private final LongSupplier clock;

    public RookGuis(
            RookUsers users,
            AlertViewers viewers,
            RecordingRequests requests,
            RecordingActions recordings,
            AvailableUpdate update,
            Server server,
            LongSupplier clock) {
        this.users = users;
        this.rows = new PlayerRows(users);
        this.viewers = viewers;
        this.requests = requests;
        this.recordings = recordings;
        this.update = update;
        this.server = server;
        this.clock = clock;
    }

    public HomeGui home(Player viewer) {
        String software = server.getName() + " " + server.getMinecraftVersion();
        return new HomeGui(this, rows, viewers, update, software, viewer);
    }

    public ProfileGui profile(String player) {
        return new ProfileGui(this, users, player);
    }

    public RecordGui record(String player) {
        return new RecordGui(requests, users, server, clock, player);
    }

    public RecordedPlayersGui recordedPlayers() {
        return new RecordedPlayersGui(this, recordings.saved());
    }

    public RecordingsGui recordings(String player) {
        return new RecordingsGui(this, player, () -> recordings.saved().of(player));
    }

    // whoever has the name now
    public RecordingsGui recordings(RecordedPlayer player) {
        return new RecordingsGui(this, player.name(), () -> recordings.saved().of(player.uniqueId()));
    }

    public RecordingGui recording(RecordingDetails recording) {
        return new RecordingGui(recordings, server, recording);
    }

    PlayersGui players(String search) {
        return new PlayersGui(this, rows, search);
    }

    // a whole name is one player, and a part of one may be many
    Gui<?> find(String typed) {
        Optional<RookUser> named = users.byName(typed);
        return named.isPresent() ? profile(named.get().name()) : players(typed);
    }
}
