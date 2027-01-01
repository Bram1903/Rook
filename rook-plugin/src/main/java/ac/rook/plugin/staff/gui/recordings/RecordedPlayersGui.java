/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.recordings;

import ac.rook.core.config.message.gui.GuiText;
import ac.rook.core.config.message.gui.record.RecordingsText;
import ac.rook.plugin.recording.saved.RecordedPlayer;
import ac.rook.plugin.recording.saved.SavedRecordings;
import ac.rook.plugin.staff.gui.home.RookGuis;
import ac.rook.plugin.staff.gui.view.Gui;
import ac.rook.plugin.staff.gui.view.Pages;
import ac.rook.plugin.staff.gui.view.slot.Icon;
import ac.rook.plugin.staff.gui.view.slot.Slot;
import ac.rook.plugin.staff.gui.view.slot.Slots;
import ac.rook.plugin.text.Placeholders;
import ac.rook.plugin.text.TimeText;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

public final class RecordedPlayersGui implements Gui<List<RecordedPlayer>> {

    private final RookGuis guis;
    private final SavedRecordings recordings;
    private final Pages pages = new Pages();

    public RecordedPlayersGui(RookGuis guis, SavedRecordings recordings) {
        this.guis = guis;
        this.recordings = recordings;
    }

    @Override
    public String permission() {
        return RecordingsGui.PERMISSION;
    }

    @Override
    public Component title(GuiText text) {
        return Placeholders.message(text.recordings().playersTitle());
    }

    @Override
    public int rows() {
        return Slots.LIST_ROWS;
    }

    @Override
    public List<RecordedPlayer> load() throws IOException {
        return recordings.players();
    }

    @Override
    public void show(List<RecordedPlayer> players, Slots slots) {
        RecordingsText text = slots.text().recordings();
        int saved = players.stream().mapToInt(RecordedPlayer::recordings).sum();
        slots.subject(Icon.of(Material.BOOKSHELF, text.name())
                .line(text.players(), "count", Integer.toString(players.size()))
                .line(text.count(), "count", SavedRecordings.count(saved)));
        slots.list(players, pages, text.none(), player -> player(player, slots.text()));
    }

    private Slot player(RecordedPlayer player, GuiText text) {
        RecordingsText recordings = text.recordings();
        Icon icon = Icon.headOf(Optional.of(player.uniqueId()), recordings.player(), "player", player.name())
                .line(recordings.count(), "count", Integer.toString(player.recordings()))
                .line(recordings.manualCount(), "count", Integer.toString(player.manual()))
                .line(recordings.newest(), "time", TimeText.of(player.newest()))
                .gap()
                .line(text.controls().open());
        return Slot.of(icon).onClick(click -> click.open(guis.recordings(player)));
    }
}
