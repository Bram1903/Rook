/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.replay;

import ac.rook.core.config.message.gui.GuiText;
import ac.rook.core.replay.playback.Replay;
import ac.rook.core.replay.playback.alert.RecordedAlert;
import ac.rook.core.replay.playback.alert.RecordedAlerts;
import ac.rook.core.replay.viewer.ReplayViewer;
import ac.rook.plugin.replay.alert.RecordedAlertFormat;
import ac.rook.plugin.staff.command.replay.ReplayCommand;
import ac.rook.plugin.staff.gui.view.Gui;
import ac.rook.plugin.staff.gui.view.Pages;
import ac.rook.plugin.staff.gui.view.slot.Icon;
import ac.rook.plugin.staff.gui.view.slot.Slot;
import ac.rook.plugin.staff.gui.view.slot.Slots;
import ac.rook.plugin.text.Placeholders;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

// a click on a flag goes to it. The next one glows
final class FlagsGui implements Gui<List<RecordedAlert.Flags>> {

    private final Replay replay;
    private final RecordedAlertFormat alerts;
    private final Optional<RecordedAlert.Flags> next;
    private final Pages pages = new Pages();

    FlagsGui(ReplayViewer viewer, RecordedAlertFormat alerts) {
        this.replay = viewer.replay().replay();
        this.alerts = alerts;
        this.next = replay.nextFlag();

        next.ifPresent(flag -> pages.goTo(Math.max(0, replay.flags().indexOf(flag))));
    }

    @Override
    public String permission() {
        return ReplayCommand.PERMISSION;
    }

    @Override
    public Component title(GuiText text) {
        return Placeholders.message(text.replayOptions().title());
    }

    @Override
    public int rows() {
        return Slots.LIST_ROWS;
    }

    @Override
    public List<RecordedAlert.Flags> load() {
        return replay.flags();
    }

    @Override
    public void show(List<RecordedAlert.Flags> flags, Slots slots) {
        GuiText text = slots.text();
        slots.subject(Icon.of(Material.BELL, text.replayOptions().flags(), "count", Integer.toString(flags.size())));
        slots.list(flags, pages, text.replayOptions().noFlags(), flag -> slot(flag, text));
    }

    private Slot slot(RecordedAlert.Flags flag, GuiText text) {
        boolean isNext = next.isPresent() && next.get().equals(flag);
        return Slot.of(alerts.icon(text.replayOptions().flag(), flag).glowing(isNext))
                .onClick(click -> {
                    click.close();
                    replay.seekTo(Duration.ofNanos(RecordedAlerts.seekTime(flag)));
                });
    }
}
