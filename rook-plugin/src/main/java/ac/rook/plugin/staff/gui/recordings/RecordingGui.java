/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.recordings;

import ac.rook.core.config.message.gui.GuiText;
import ac.rook.core.config.message.gui.record.RecordingText;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.export.ExportOptions;
import ac.rook.plugin.recording.export.StaffExports;
import ac.rook.plugin.staff.command.replay.ReplayCommand;
import ac.rook.plugin.staff.gui.view.Click;
import ac.rook.plugin.staff.gui.view.Gui;
import ac.rook.plugin.staff.gui.view.slot.Icon;
import ac.rook.plugin.staff.gui.view.slot.Slot;
import ac.rook.plugin.staff.gui.view.slot.Slots;
import ac.rook.plugin.text.Placeholders;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.stream.Stream;

public final class RecordingGui implements Gui<RecordingDetails> {

    public static final String DELETE_PERMISSION = "rook.gui.recordings.delete";

    private static final int SHARE = 20;
    private static final int EXPORT = 21;
    private static final int WATCH = 22;
    private static final int DELETE = 24;

    private final RecordingActions tools;
    private final Server server;
    private final RecordingDetails recording;

    public RecordingGui(RecordingActions tools, Server server, RecordingDetails recording) {
        this.tools = tools;
        this.server = server;
        this.recording = recording;
    }

    @Override
    public String permission() {
        return RecordingsGui.PERMISSION;
    }

    @Override
    public Component title(GuiText text) {
        return Placeholders.message(text.recording().title());
    }

    @Override
    public int rows() {
        return 4;
    }

    @Override
    public RecordingDetails load() {
        return recording;
    }

    @Override
    public void show(RecordingDetails opened, Slots slots) {
        RecordingText text = slots.text().recording();
        slots.subject(new RecordingIcon(recording, slots.text()).icon());
        Icon share = Icon.of(Material.PAPER, text.share())
                .line(text.shareInfo())
                .gap()
                .line(text.shareHint());
        slots.set(SHARE, Slot.of(share).onClick(click -> share(click, slots.text())));
        Icon watch = Icon.of(Material.SPYGLASS, text.watch())
                .line(text.watchInfo())
                .gap()
                .line(text.watchHint());
        slots.set(WATCH, Slot.of(watch).onClick(ReplayCommand.PERMISSION, this::watch));
        Icon export = Icon.of(Material.ENDER_CHEST, text.export())
                .line(text.exportInfo())
                .line(text.exportUpload())
                .gap()
                .line(text.exportHint());
        slots.set(
                EXPORT,
                Slot.of(export)
                        .onClick(StaffExports.PERMISSION, click -> export(click, false))
                        .onRightClick(StaffExports.PERMISSION, click -> export(click, true)));
        Icon delete = Icon.of(Material.LAVA_BUCKET, text.delete()).line(text.deleteInfo());
        slots.set(DELETE, Slot.of(delete).onShiftClick(DELETE_PERMISSION, click -> delete(click, text)));
    }

    private void export(Click click, boolean upload) {
        click.close();
        tools.exports().export(click.viewer(), recording.name().text(), new ExportOptions(upload, false));
    }

    private void watch(Click click) {
        click.close();
        tools.watched().watch(click.viewer(), recording.name().text(), Duration.ZERO);
    }

    private void share(Click click, GuiText text) {
        Icon face = new RecordingIcon(recording, text).icon();
        Component hover = Component.join(
                JoinConfiguration.newlines(),
                Stream.concat(
                                Stream.of(face.name()),
                                face.gap().line(text.recording().copy()).lore().stream())
                        .toList());
        String staff = click.viewer().getName();
        Component shared = Placeholders.message(
                        text.recording().shared(),
                        "staff",
                        staff,
                        "player",
                        recording.player(),
                        "file",
                        recording.name().file())
                .hoverEvent(hover)
                .clickEvent(ClickEvent.copyToClipboard(recording.name().file()));
        for (Player online : server.getOnlinePlayers()) {
            if (online.hasPermission(RecordingsGui.PERMISSION)) {
                online.sendMessage(shared);
            }
        }
        click.close();
    }

    private void delete(Click click, RecordingText text) {
        click.work(() -> deleteRecording(click.viewer(), text), click::back);
    }

    private void deleteRecording(Player staff, RecordingText text) {
        tools.saved()
                .delete(recording, staff.getName())
                .map(cause -> Placeholders.message(
                        text.notDeleted(), "file", recording.name().file(), "cause", cause))
                .ifPresent(staff::sendMessage);
    }
}
