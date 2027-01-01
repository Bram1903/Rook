/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.player.list;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.gui.GuiText;
import ac.rook.core.config.message.gui.player.PlayersText;
import ac.rook.plugin.staff.gui.home.RookGuis;
import ac.rook.plugin.staff.gui.view.Gui;
import ac.rook.plugin.staff.gui.view.Pages;
import ac.rook.plugin.staff.gui.view.slot.Icon;
import ac.rook.plugin.staff.gui.view.slot.Slot;
import ac.rook.plugin.staff.gui.view.slot.Slots;
import ac.rook.plugin.text.Placeholders;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class PlayersGui implements Gui<List<PlayerRow>> {

    public static final String PERMISSION = "rook.gui.players";

    private final RookGuis guis;
    private final PlayerRows rows;
    private final String search;
    private final Pages pages = new Pages();
    private boolean onlyFlagged;
    private PlayerOrder order = PlayerOrder.LEVEL;

    // a search is a part of a name, and an empty one shows everybody
    public PlayersGui(RookGuis guis, PlayerRows rows, String search) {
        this.guis = guis;
        this.rows = rows;
        this.search = search;
    }

    @Override
    public String permission() {
        return PERMISSION;
    }

    @Override
    public Component title(GuiText text) {
        return Placeholders.message(text.players().title());
    }

    @Override
    public int rows() {
        return Slots.LIST_ROWS;
    }

    @Override
    public boolean live() {
        return true;
    }

    @Override
    public List<PlayerRow> load() {
        String part = search.toLowerCase(Locale.ROOT);
        return rows.online().stream()
                .filter(row -> row.name().toLowerCase(Locale.ROOT).contains(part))
                .toList();
    }

    @Override
    public void show(List<PlayerRow> online, Slots slots) {
        PlayersText text = slots.text().players();
        List<PlayerRow> shown = online.stream()
                .filter(row -> !onlyFlagged || row.flagged())
                .sorted(order.comparator())
                .toList();
        slots.subject(subject(online, text));
        slots.list(shown, pages, none(text), row -> player(row, shown.indexOf(row) + 1, slots.text()));
        slots.set(Slots.FILTER, filter(slots.text()));
        slots.set(Slots.ORDER, order(slots.text()));
    }

    private Slot player(PlayerRow row, int rank, GuiText text) {
        Icon icon = row.icon(text.player(), rank).gap().line(text.controls().open());
        return Slot.of(icon).onClick(click -> click.open(guis.profile(row.name())));
    }

    private Icon subject(List<PlayerRow> online, PlayersText text) {
        long flagged = online.stream().filter(PlayerRow::flagged).count();
        Icon icon = Icon.of(Material.PLAYER_HEAD, text.name());
        if (!search.isEmpty()) {
            icon = icon.line(text.search(), "search", search);
        }
        return icon.line(text.online(), "count", Integer.toString(online.size()))
                .line(text.flagged(), "count", Long.toString(flagged));
    }

    private Message none(PlayersText text) {
        if (onlyFlagged) {
            return text.noneFlagged();
        }
        return search.isEmpty() ? text.none() : text.noneFound();
    }

    private Slot filter(GuiText text) {
        PlayersText players = text.players();
        List<String> choices =
                List.of(Placeholders.plain(players.everyone()), Placeholders.plain(players.onlyFlagged()));
        Icon icon = Icon.of(Material.HOPPER, players.filter()).choices(choices, onlyFlagged ? 1 : 0, text.controls());
        return Slot.of(icon).onClick(_ -> {
            onlyFlagged = !onlyFlagged;
            pages.first();
        });
    }

    private Slot order(GuiText text) {
        List<String> choices = Arrays.stream(PlayerOrder.values())
                .map(each -> Placeholders.plain(each.text(text.players())))
                .toList();
        Icon icon =
                Icon.of(Material.COMPARATOR, text.players().order()).choices(choices, order.ordinal(), text.controls());
        return Slot.of(icon).onClick(_ -> {
            order = order.next();
            pages.first();
        });
    }
}
