/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.player.profile;

import ac.rook.api.user.RookUsers;
import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.gui.GuiText;
import ac.rook.core.config.message.gui.player.ProfileText;
import ac.rook.plugin.staff.gui.home.RookGuis;
import ac.rook.plugin.staff.gui.player.list.PlayerRow;
import ac.rook.plugin.staff.gui.player.list.PlayersGui;
import ac.rook.plugin.staff.gui.record.RecordGui;
import ac.rook.plugin.staff.gui.recordings.RecordingsGui;
import ac.rook.plugin.staff.gui.view.Gui;
import ac.rook.plugin.staff.gui.view.slot.Icon;
import ac.rook.plugin.staff.gui.view.slot.Slot;
import ac.rook.plugin.staff.gui.view.slot.Slots;
import ac.rook.plugin.text.Placeholders;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

// the values are empty for a player who is not online
public final class ProfileGui implements Gui<Optional<ProfileValues>> {

    private static final int CHECKS = 19;
    private static final int MODS = 21;
    private static final int EXEMPTIONS = 23;
    private static final int MITIGATIONS = 25;
    private static final int RECORDINGS = 39;
    private static final int RECORD = 41;
    private static final int MAX_LINES = 12;

    private final RookGuis guis;
    private final RookUsers users;
    private final String player;

    public ProfileGui(RookGuis guis, RookUsers users, String player) {
        this.guis = guis;
        this.users = users;
        this.player = player;
    }

    @Override
    public String permission() {
        return PlayersGui.PERMISSION;
    }

    @Override
    public Component title(GuiText text) {
        return Placeholders.message(text.profile().title(), "player", player);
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
    public Optional<ProfileValues> load() {
        return users.byName(player).map(ProfileValues::of);
    }

    @Override
    public void show(Optional<ProfileValues> values, Slots slots) {
        GuiText text = slots.text();
        values.ifPresentOrElse(
                online -> session(online, slots),
                () -> slots.subject(Icon.of(Material.PLAYER_HEAD, text.profile().name(), "player", player)
                        .line(text.profile().offline())));
        slots.set(
                RECORDINGS,
                Slot.of(Icon.of(Material.BOOKSHELF, text.profile().recordings())
                                .line(text.controls().open()))
                        .onClick(RecordingsGui.PERMISSION, click -> click.open(guis.recordings(player))));
        slots.set(
                RECORD,
                Slot.of(Icon.of(Material.REDSTONE_TORCH, text.profile().record())
                                .line(text.controls().open()))
                        .onClick(RecordGui.PERMISSION, click -> click.open(guis.record(player))));
    }

    private static void session(ProfileValues values, Slots slots) {
        ProfileText text = slots.text().profile();
        PlayerRow player = values.player();
        Icon head = Icon.headOf(player.uuid(), text.name(), "player", player.name());
        slots.subject(player.describe(head, slots.text().player()));
        slots.set(
                CHECKS, list(Icon.of(Material.TARGET, text.checks()), values.levels(), text.noLevels(), text, level -> {
                    String count = Integer.toString(level.getValue());
                    return Placeholders.message(
                            text.check(), "check", level.getKey().name(), "level", count);
                }));
        slots.set(
                MODS,
                list(
                        Icon.of(Material.CRAFTING_TABLE, text.mods()),
                        values.mods(),
                        text.noMods(),
                        text,
                        mod -> Placeholders.message(text.mod(), "mod", mod)));
        slots.set(
                EXEMPTIONS,
                list(
                        Icon.of(Material.NAME_TAG, text.exemptions()),
                        values.exemptions(),
                        text.noExemptions(),
                        text,
                        line -> Placeholders.message(
                                text.exemption(), "reason", line.name(), "left", line.left(text.noEnd()))));
        slots.set(
                MITIGATIONS,
                list(
                        Icon.of(Material.SHIELD, text.mitigations()),
                        values.mitigations(),
                        text.noMitigations(),
                        text,
                        line -> Placeholders.message(
                                text.mitigation(), "mitigation", line.name(), "left", line.left(text.noEnd()))));
    }

    private static <T> Slot list(
            Icon icon, List<T> entries, Message none, ProfileText text, Function<T, Component> line) {
        if (entries.isEmpty()) {
            return Slot.of(icon.line(none));
        }
        Icon listed = icon;
        for (T entry : entries.subList(0, Math.min(MAX_LINES, entries.size()))) {
            listed = listed.line(line.apply(entry));
        }
        int left = entries.size() - MAX_LINES;
        return Slot.of(left > 0 ? listed.line(text.more(), "count", Integer.toString(left)) : listed);
    }
}
