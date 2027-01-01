/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.view.slot;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.gui.ControlsText;
import ac.rook.plugin.text.Placeholders;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record Icon(Material material, Component name, List<Component> lore, boolean glows, IconType type) {

    // an empty slot. An icon without a name has no tooltip
    public static final Icon EMPTY = of(Material.AIR, Component.empty());

    static final Icon BACKGROUND = of(Material.GRAY_STAINED_GLASS_PANE, Component.empty());

    public Icon {
        lore = List.copyOf(lore);
    }

    public static Icon of(Material material, Message name, String... placeholders) {
        return of(material, Placeholders.message(name, placeholders));
    }

    public static Icon headOf(UUID player, Message name, String... placeholders) {
        return new Icon(
                Material.PLAYER_HEAD,
                Placeholders.message(name, placeholders),
                List.of(),
                false,
                new IconType.Head(player));
    }

    // without the skin where the uuid is not known
    public static Icon headOf(Optional<UUID> player, Message name, String... placeholders) {
        return player.map(uuid -> headOf(uuid, name, placeholders))
                .orElseGet(() -> of(Material.PLAYER_HEAD, name, placeholders));
    }

    public static Icon of(Material material, Component name) {
        return new Icon(material, name, List.of(), false, IconType.PLAIN);
    }

    // the item itself, with the lines below its own
    public static Icon of(ItemStack item) {
        return new Icon(item.getType(), Component.empty(), List.of(), false, new IconType.Item(item));
    }

    public Icon line(Message line, String... placeholders) {
        return line(Placeholders.message(line, placeholders));
    }

    public Icon line(Component line) {
        List<Component> lines = new ArrayList<>(lore);
        lines.add(line);
        return new Icon(material, name, lines, glows, type);
    }

    public Icon gap() {
        return lore.isEmpty() ? this : line(Component.empty());
    }

    public Icon choices(List<String> choices, int chosen, ControlsText text) {
        return choices(choices, chosen, text, text.change());
    }

    // every choice on a line, with the chosen one marked, and what a click does
    public Icon choices(List<String> choices, int chosen, ControlsText text, Message hint) {
        Icon icon = this;
        for (int index = 0; index < choices.size(); index++) {
            icon = icon.line(index == chosen ? text.chosen() : text.option(), "option", choices.get(index));
        }
        return icon.gap().line(hint);
    }

    Icon locked(ControlsText text) {
        return of(Material.GRAY_DYE, name).line(text.locked());
    }

    public Icon glowing(boolean glowing) {
        return new Icon(material, name, lore, glowing, type);
    }
}
