/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.home;

import ac.rook.core.config.message.gui.GuiText;
import ac.rook.core.config.message.gui.HomeText;
import ac.rook.core.config.message.gui.player.PlayersText;
import ac.rook.platform.build.PublishedBuild;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import ac.rook.plugin.staff.command.alerts.AlertsCommand;
import ac.rook.plugin.staff.command.alerts.ConnectionCommand;
import ac.rook.plugin.staff.command.alerts.MitigationsCommand;
import ac.rook.plugin.staff.command.alerts.VerboseCommand;
import ac.rook.plugin.staff.command.gui.GuiCommand;
import ac.rook.plugin.staff.command.replay.ReplayCommand;
import ac.rook.plugin.staff.gui.player.list.PlayerRow;
import ac.rook.plugin.staff.gui.player.list.PlayerRows;
import ac.rook.plugin.staff.gui.player.list.PlayersGui;
import ac.rook.plugin.staff.gui.record.RecordGui;
import ac.rook.plugin.staff.gui.recordings.RecordingsGui;
import ac.rook.plugin.staff.gui.view.Gui;
import ac.rook.plugin.staff.gui.view.Toggle;
import ac.rook.plugin.staff.gui.view.slot.Icon;
import ac.rook.plugin.staff.gui.view.slot.Slot;
import ac.rook.plugin.staff.gui.view.slot.Slots;
import ac.rook.plugin.text.BuildText;
import ac.rook.plugin.text.Placeholders;
import ac.rook.plugin.update.AvailableUpdate;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class HomeGui implements Gui<HomeValues> {

    private static final int PLAYERS = 19;
    private static final int FIND = 21;
    private static final int RECORDINGS = 23;
    private static final int RECORD = 25;
    private static final int ALERTS = 36;
    private static final int VERBOSE = 38;
    private static final int MITIGATIONS = 40;
    private static final int CONNECTIONS = 42;
    private static final int REPLAY_MITIGATIONS = 44;
    private static final int TOP = 3;

    private final RookGuis guis;
    private final PlayerRows rows;
    private final AlertViewers viewers;
    private final AvailableUpdate update;
    private final String server;
    private final Player viewer;
    private final UUID viewerId;

    HomeGui(
            RookGuis guis,
            PlayerRows rows,
            AlertViewers viewers,
            AvailableUpdate update,
            String server,
            Player viewer) {
        this.guis = guis;
        this.rows = rows;
        this.viewers = viewers;
        this.update = update;
        this.server = server;
        this.viewer = viewer;
        this.viewerId = viewer.getUniqueId();
    }

    @Override
    public String permission() {
        return GuiCommand.INFO.permission();
    }

    @Override
    public Component title(GuiText text) {
        return Placeholders.message(text.home().title());
    }

    @Override
    public int rows() {
        return 5;
    }

    @Override
    public boolean live() {
        return true;
    }

    @Override
    public HomeValues load() {
        return new HomeValues(
                rows.online(),
                viewers.checks().on(viewerId),
                viewers.verbose().on(viewerId),
                viewers.mitigations().on(viewerId),
                viewers.connections().on(viewerId),
                viewers.replayMitigations().on(viewerId));
    }

    @Override
    public void show(HomeValues values, Slots slots) {
        GuiText text = slots.text();
        slots.subject(about(text.home()));
        slots.set(PLAYERS, players(values.online(), text));
        slots.set(FIND, find(text.home()));
        slots.set(RECORDINGS, recordings(text));
        slots.set(RECORD, record(text.home()));
        slots.set(ALERTS, alerts(values.alerts(), text));
        slots.set(VERBOSE, verbose(values.verbose(), text));
        slots.set(MITIGATIONS, mitigations(values.mitigations(), text));
        slots.set(CONNECTIONS, connections(values.connections(), text));
        slots.set(REPLAY_MITIGATIONS, replayMitigations(values.replayMitigations(), text));
    }

    private Icon about(HomeText text) {
        Icon icon = Icon.of(Material.NETHER_STAR, text.about()).line(text.version(), "version", BuildText.current());
        Optional<PublishedBuild> newer = update.visibleTo(viewer);
        if (newer.isPresent()) {
            icon = icon.line(text.update(), "version", newer.get().version().toString());
        }
        return icon.line(text.server(), "server", server);
    }

    private Slot players(List<PlayerRow> online, GuiText text) {
        PlayersText players = text.players();
        List<PlayerRow> top = online.stream()
                .filter(PlayerRow::flagged)
                .sorted(Comparator.comparingInt(PlayerRow::flags).reversed())
                .limit(TOP)
                .toList();
        Icon icon = Icon.of(Material.PLAYER_HEAD, players.name())
                .line(players.online(), "count", Integer.toString(online.size()))
                .gap();
        if (top.isEmpty()) {
            icon = icon.line(players.noneFlagged());
        }
        for (int index = 0; index < top.size(); index++) {
            PlayerRow row = top.get(index);
            String rank = Integer.toString(index + 1);
            String flags = Integer.toString(row.flags());
            icon = icon.line(players.top(), "rank", rank, "player", row.name(), "flags", flags);
        }
        return Slot.of(icon.gap().line(text.controls().open()))
                .onClick(PlayersGui.PERMISSION, click -> click.open(guis.players("")));
    }

    private Slot find(HomeText text) {
        return Slot.of(Icon.of(Material.SPYGLASS, text.find()).line(text.findHint()))
                .onClick(
                        PlayersGui.PERMISSION,
                        click -> click.prompt(text.findPrompt(), typed -> click.open(guis.find(typed))));
    }

    private Slot recordings(GuiText text) {
        return Slot.of(Icon.of(Material.BOOKSHELF, text.recordings().name())
                        .line(text.controls().open()))
                .onClick(RecordingsGui.PERMISSION, click -> click.open(guis.recordedPlayers()));
    }

    private Slot record(HomeText text) {
        return Slot.of(Icon.of(Material.REDSTONE_TORCH, text.record()).line(text.findHint()))
                .onClick(
                        RecordGui.PERMISSION,
                        click -> click.prompt(text.recordPrompt(), typed -> click.open(guis.record(typed))));
    }

    private Slot alerts(boolean on, GuiText text) {
        return new Toggle(Material.BELL, text.home().alerts(), text.home().alertsInfo())
                .slot(on, text, AlertsCommand.INFO.permission(), () -> viewers.toggleChecks(viewerId));
    }

    private Slot verbose(boolean on, GuiText text) {
        return new Toggle(
                        Material.WRITABLE_BOOK,
                        text.home().verbose(),
                        text.home().verboseInfo())
                .slot(
                        on,
                        text,
                        VerboseCommand.INFO.permission(),
                        () -> viewers.verbose().toggle(viewerId));
    }

    private Slot mitigations(boolean on, GuiText text) {
        return new Toggle(
                        Material.SHIELD, text.home().mitigations(), text.home().mitigationsInfo())
                .slot(
                        on,
                        text,
                        MitigationsCommand.INFO.permission(),
                        () -> viewers.mitigations().toggle(viewerId));
    }

    private Slot connections(boolean on, GuiText text) {
        return new Toggle(
                        Material.COMPASS, text.home().connections(), text.home().connectionsInfo())
                .slot(
                        on,
                        text,
                        ConnectionCommand.INFO.permission(),
                        () -> viewers.connections().toggle(viewerId));
    }

    private Slot replayMitigations(boolean on, GuiText text) {
        return new Toggle(
                        Material.SPECTRAL_ARROW,
                        text.home().replayMitigations(),
                        text.home().replayMitigationsInfo())
                .slot(
                        on,
                        text,
                        ReplayCommand.PERMISSION,
                        () -> viewers.replayMitigations().toggle(viewerId));
    }
}
