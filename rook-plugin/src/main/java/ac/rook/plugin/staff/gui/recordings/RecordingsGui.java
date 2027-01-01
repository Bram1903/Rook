/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.recordings;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.gui.GuiText;
import ac.rook.core.config.message.gui.record.RecordingsText;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.saved.SavedRecordings;
import ac.rook.plugin.staff.gui.home.RookGuis;
import ac.rook.plugin.staff.gui.view.Gui;
import ac.rook.plugin.staff.gui.view.Pages;
import ac.rook.plugin.staff.gui.view.slot.Icon;
import ac.rook.plugin.staff.gui.view.slot.Slot;
import ac.rook.plugin.staff.gui.view.slot.Slots;
import ac.rook.plugin.text.Placeholders;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

public final class RecordingsGui implements Gui<List<RecordingDetails>> {

    public static final String PERMISSION = "rook.gui.recordings";

    private final RookGuis guis;
    private final String player;
    private final Source source;
    private final Pages pages = new Pages();
    private RecordingFilter filter = RecordingFilter.ALL;

    public RecordingsGui(RookGuis guis, String player, Source source) {
        this.guis = guis;
        this.player = player;
        this.source = source;
    }

    @Override
    public String permission() {
        return PERMISSION;
    }

    @Override
    public Component title(GuiText text) {
        return Placeholders.message(text.recordings().title(), "player", player);
    }

    @Override
    public int rows() {
        return Slots.LIST_ROWS;
    }

    @Override
    public List<RecordingDetails> load() throws IOException {
        return source.read();
    }

    @Override
    public void show(List<RecordingDetails> recordings, Slots slots) {
        GuiText text = slots.text();
        slots.subject(subject(recordings, text.recordings()));
        Message none = recordings.isEmpty()
                ? text.recordings().none()
                : text.recordings().noneShown();
        slots.list(filter.shown(recordings), pages, none, recording -> recording(recording, text));
        slots.set(Slots.FILTER, kind(text));
        slots.set(Slots.ORDER, reason(recordings, text));
    }

    private Icon subject(List<RecordingDetails> recordings, RecordingsText text) {
        Optional<UUID> uuid =
                recordings.stream().map(RecordingDetails::uniqueId).findFirst();
        return Icon.headOf(uuid, text.player(), "player", player)
                .line(text.count(), "count", SavedRecordings.count(recordings.size()));
    }

    private Slot recording(RecordingDetails recording, GuiText text) {
        Icon icon = new RecordingIcon(recording, text)
                .icon()
                .gap()
                .line(text.controls().open());
        return Slot.of(icon).onClick(click -> click.open(guis.recording(recording)));
    }

    private Slot kind(GuiText text) {
        List<String> choices = Stream.of(
                        text.recordings().all(),
                        text.recordings().manual(),
                        text.recordings().automatic())
                .map(choice -> Placeholders.plain(choice))
                .toList();
        int chosen =
                filter.kind().map(kind -> kind == RecordingKind.MANUAL ? 1 : 2).orElse(0);
        Icon icon = Icon.of(Material.HOPPER, text.recordings().kind()).choices(choices, chosen, text.controls());
        return filter(icon, filter.nextKind());
    }

    private Slot reason(List<RecordingDetails> recordings, GuiText text) {
        List<String> reasons = RecordingFilter.reasons(recordings);
        List<String> choices = Stream.concat(
                        Stream.of(Placeholders.plain(text.recordings().all())), reasons.stream())
                .toList();
        Icon icon = Icon.of(Material.NAME_TAG, text.recordings().reason())
                .choices(choices, filter.reasonIndex(reasons) + 1, text.controls());
        return filter(icon, filter.nextReason(recordings));
    }

    private Slot filter(Icon icon, RecordingFilter next) {
        return Slot.of(icon).onClick(_ -> {
            filter = next;
            pages.first();
        });
    }

    @FunctionalInterface
    public interface Source {

        List<RecordingDetails> read() throws IOException;
    }
}
