/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.replay;

import ac.rook.core.config.message.gui.GuiText;
import ac.rook.core.config.message.gui.record.ReplayOptionsText;
import ac.rook.core.replay.playback.Replay;
import ac.rook.core.replay.playback.ReplayStatus;
import ac.rook.core.replay.viewer.ReplayViewer;
import ac.rook.plugin.replay.alert.ReplayTime;
import ac.rook.plugin.replay.file.ViewedReplay;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import ac.rook.plugin.staff.command.replay.ReplayCommand;
import ac.rook.plugin.staff.gui.replay.status.ReplayStatusGui;
import ac.rook.plugin.staff.gui.view.Gui;
import ac.rook.plugin.staff.gui.view.Toggle;
import ac.rook.plugin.staff.gui.view.slot.Icon;
import ac.rook.plugin.staff.gui.view.slot.Slot;
import ac.rook.plugin.staff.gui.view.slot.Slots;
import ac.rook.plugin.text.Placeholders;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.permissions.Permissible;

import java.util.List;
import java.util.concurrent.TimeUnit;

// what the hotbar of a viewer has no room for
final class ReplayOptionsGui implements Gui<ReplayOptionsValues> {

    private static final int STATUS = 36;
    private static final int VIEW = 38;
    private static final int HUD = 40;
    private static final int CHAT = 42;
    private static final int MITIGATIONS = 44;

    private final ReplayGuis guis;
    private final ReplayViewer viewer;
    private final Replay replay;
    private final AlertViewers viewers;
    private final ViewedReplay viewed;

    ReplayOptionsGui(ReplayGuis guis, ReplayViewer viewer, AlertViewers viewers, ViewedReplay viewed) {
        this.guis = guis;
        this.viewer = viewer;
        this.replay = viewer.replay().replay();
        this.viewers = viewers;
        this.viewed = viewed;
    }

    @Override
    public String permission() {
        return ReplayCommand.PERMISSION;
    }

    // a guest needs no permission, only the invite
    @Override
    public boolean allows(Permissible viewer) {
        return !viewed.hosted() || viewer.hasPermission(permission());
    }

    @Override
    public Component title(GuiText text) {
        return Placeholders.message(text.replayOptions().title());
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
    public ReplayOptionsValues load() throws Exception {
        ReplayStatus status = replay.nextStatus().get(ReplayStatusGui.MAX_READ_SECONDS, TimeUnit.SECONDS);
        return new ReplayOptionsValues(
                status,
                viewer.asPlayer(),
                viewer.replay().view().hud().on(),
                viewers.replayChat().on(viewer.uniqueId()),
                viewers.replayMitigations().on(viewer.uniqueId()));
    }

    @Override
    public void show(ReplayOptionsValues values, Slots slots) {
        GuiText text = slots.text();
        ReplayOptionsText options = text.replayOptions();
        slots.subject(subject(values.status(), options));
        if (viewed.hosted()) {
            new HostOptions(guis, viewer).show(values.status().speed(), slots);
        }
        slots.set(VIEW, view(values.asPlayer(), text));
        slots.set(HUD, hud(values.hud(), text));
        if (slots.allows(ReplayCommand.PERMISSION)) {
            slots.set(STATUS, status(text));
            slots.set(CHAT, chat(values.chat(), text));
            slots.set(MITIGATIONS, mitigations(values.mitigations(), text));
        }
    }

    private Icon subject(ReplayStatus status, ReplayOptionsText text) {
        return Icon.of(Material.PLAYER_HEAD, text.name(), "player", viewed.player())
                .line(
                        text.time(),
                        "time",
                        ReplayTime.text(status.nanos()),
                        "length",
                        ReplayTime.text(status.lengthNanos()));
    }

    private Slot view(boolean asPlayer, GuiText text) {
        ReplayOptionsText options = text.replayOptions();
        List<String> views = List.of(Placeholders.plain(options.viewFree()), Placeholders.plain(options.viewPlayer()));
        Icon icon = Icon.of(Material.ENDER_EYE, options.view())
                .choices(views, asPlayer ? 1 : 0, text.controls())
                .line(options.goToPlayer());
        return Slot.of(icon)
                .onClick(ReplayGuis.closed(viewer::switchView))
                .onRightClick(ReplayGuis.closed(viewer::goToPlayer));
    }

    private Slot status(GuiText text) {
        ReplayOptionsText options = text.replayOptions();
        Icon icon = Icon.of(Material.CHEST, options.status())
                .line(options.statusInfo(), "player", viewed.player())
                .gap()
                .line(text.controls().open());
        return Slot.of(icon).onClick(click -> click.open(guis.status(viewed)));
    }

    private Slot hud(boolean on, GuiText text) {
        ReplayOptionsText options = text.replayOptions();
        return new Toggle(Material.PAINTING, options.hud(), options.hudInfo()).slot(on, text, viewer::toggleHud);
    }

    private Slot chat(boolean on, GuiText text) {
        ReplayOptionsText options = text.replayOptions();
        return new Toggle(Material.WRITABLE_BOOK, options.chat(), options.chatInfo())
                .slot(on, text, () -> viewers.replayChat().toggle(viewer.uniqueId()));
    }

    private Slot mitigations(boolean on, GuiText text) {
        return new Toggle(
                        Material.SHIELD,
                        text.home().replayMitigations(),
                        text.home().replayMitigationsInfo())
                .slot(on, text, () -> viewers.replayMitigations().toggle(viewer.uniqueId()));
    }
}
