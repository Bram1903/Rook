/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.replay.status;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.gui.GuiText;
import ac.rook.core.config.message.gui.record.ReplayStatusText;
import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.replay.scene.status.PlayerStatus;
import ac.rook.core.replay.scene.status.Vitals;
import ac.rook.core.replay.scene.status.effect.ActiveEffect;
import ac.rook.core.replay.scene.status.effect.EffectTime;
import ac.rook.core.replay.scene.view.ShownReplay;
import ac.rook.core.replay.world.player.inventory.RecordedInventory;
import ac.rook.plugin.replay.alert.ReplayTime;
import ac.rook.plugin.staff.command.replay.ReplayCommand;
import ac.rook.plugin.staff.gui.view.Gui;
import ac.rook.plugin.staff.gui.view.slot.Icon;
import ac.rook.plugin.staff.gui.view.slot.Slot;
import ac.rook.plugin.staff.gui.view.slot.Slots;
import ac.rook.plugin.text.Placeholders;
import ac.rook.plugin.text.PlainText;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

// the recorded player where the replay is, with their items as the game's own inventory has them
public final class ReplayStatusGui implements Gui<ReplayStatusValues> {

    public static final long MAX_READ_SECONDS = 2;

    private static final int[] WORN = {
        InventoryIndex.HEAD, InventoryIndex.CHEST, InventoryIndex.LEGS, InventoryIndex.FEET, InventoryIndex.OFF_HAND
    };
    private static final int FIRST_WORN = 9;
    private static final int EFFECTS = 15;
    private static final int CLIENT = 16;
    private static final int MODS = 17;
    private static final int FIRST_MAIN = 18;
    private static final int FIRST_HOTBAR = 45;

    private final ShownReplay replay;
    private final ConfigHolder config;
    private final String player;

    public ReplayStatusGui(ShownReplay replay, ConfigHolder config, String player) {
        this.replay = replay;
        this.config = config;
        this.player = player;
    }

    @Override
    public String permission() {
        return ReplayCommand.PERMISSION;
    }

    @Override
    public Component title(GuiText text) {
        return Placeholders.message(text.replayStatus().title(), "player", player);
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
    public ReplayStatusValues load() throws Exception {
        PlayerStatus status = replay.playerStatus().get(MAX_READ_SECONDS, TimeUnit.SECONDS);
        return ReplayStatusValues.of(status, config.current().mods());
    }

    @Override
    public void show(ReplayStatusValues values, Slots slots) {
        ReplayStatusText text = slots.text().replayStatus();
        PlayerStatus status = values.player();
        slots.subject(subject(status, text));
        slots.set(EFFECTS, Slot.of(effects(status, text)));
        slots.set(CLIENT, Slot.of(client(status, text)));
        slots.set(MODS, Slot.of(mods(values.mods(), text)));
        items(status.inventory(), new RecordedItems(text), text, slots);
    }

    private static void items(RecordedInventory inventory, RecordedItems items, ReplayStatusText text, Slots slots) {
        for (int index = 0; index < WORN.length; index++) {
            slots.set(FIRST_WORN + index, Slot.of(items.icon(inventory.slot(WORN[index]))));
        }
        for (int index = InventoryIndex.HOTBAR_SIZE; index < InventoryIndex.ITEMS_SIZE; index++) {
            int slot = FIRST_MAIN + index - InventoryIndex.HOTBAR_SIZE;
            slots.set(slot, Slot.of(items.icon(inventory.slot(index))));
        }
        for (int index = 0; index < InventoryIndex.HOTBAR_SIZE; index++) {
            Icon icon = items.icon(inventory.slot(index));
            boolean marked = index == inventory.selected() && icon != Icon.EMPTY;
            slots.set(FIRST_HOTBAR + index, Slot.of(marked ? icon.line(text.inHand()) : icon));
        }
    }

    private static Icon subject(PlayerStatus status, ReplayStatusText text) {
        Icon icon = Icon.headOf(
                status.recording().uniqueId(),
                text.name(),
                "player",
                status.recording().player());
        if (status.vitals().isPresent()) {
            Vitals vitals = status.vitals().get();
            icon = icon.line(text.health(), "health", number(vitals.health()))
                    .line(text.food(), "food", Integer.toString(vitals.food()))
                    .line(text.saturation(), "saturation", number(vitals.saturation()));
        } else {
            icon = icon.line(text.unknownHealth());
        }
        return status.pingMillis().isPresent()
                ? icon.line(
                        text.ping(),
                        "ping",
                        Integer.toString(status.pingMillis().get()))
                : icon.line(text.unknownPing());
    }

    private static Icon effects(PlayerStatus status, ReplayStatusText text) {
        Icon icon = Icon.of(Material.BREWING_STAND, text.effects());
        List<ActiveEffect> active = status.effects().active();
        if (active.isEmpty()) {
            return icon.line(text.noEffects());
        }
        for (ActiveEffect effect : active) {
            icon = icon.line(
                    text.effect(),
                    "effect",
                    PlainText.words(effect.effect().identifier().path()),
                    "level",
                    Integer.toString(effect.amplifier() + 1),
                    "left",
                    left(effect.left(), text));
        }
        return status.effects().tickRate().sent() ? icon : icon.line(text.noTickRate());
    }

    private static String left(EffectTime left, ReplayStatusText text) {
        return switch (left) {
            case EffectTime.Left(Duration time) -> ReplayTime.text(time.toNanos());
            case EffectTime.Endless _ -> Placeholders.plain(text.noEnd());
            case EffectTime.Unknown _ -> Placeholders.plain(text.unknownTime());
        };
    }

    private static Icon client(PlayerStatus status, ReplayStatusText text) {
        Icon icon = Icon.of(Material.COMMAND_BLOCK, text.client())
                .line(text.release(), "release", status.recording().release().name());
        String brand = status.client().brand();
        return brand != null
                ? icon.line(text.brand(), "brand", PlainText.brand(brand))
                : icon.line(text.unknownBrand());
    }

    private static Icon mods(List<String> mods, ReplayStatusText text) {
        Icon icon = Icon.of(Material.CRAFTING_TABLE, text.mods());
        if (mods.isEmpty()) {
            return icon.line(text.noMods());
        }
        for (String mod : mods) {
            icon = icon.line(text.mod(), "mod", mod);
        }
        return icon;
    }

    private static String number(float value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
