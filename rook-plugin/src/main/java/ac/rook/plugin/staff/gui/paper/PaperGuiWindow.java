/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.paper;

import ac.rook.plugin.staff.gui.view.slot.Icon;
import ac.rook.plugin.staff.gui.view.slot.IconType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class PaperGuiWindow implements GuiWindow {

    @Override
    public Inventory create(InventoryHolder gui, int size, Component title) {
        return Bukkit.createInventory(gui, size, title);
    }

    @Override
    public void paint(Inventory inventory, int slot, Icon icon) {
        inventory.setItem(slot, item(icon));
    }

    @Override
    public boolean open(Player viewer, Inventory inventory) {
        return viewer.openInventory(inventory) != null;
    }

    @Override
    public void close(Player viewer) {
        viewer.closeInventory();
    }

    @Override
    public boolean onViewerThread(Player viewer) {
        return Bukkit.isOwnedByCurrentRegion(viewer);
    }

    private static ItemStack item(Icon icon) {
        if (icon.type() instanceof IconType.Item(ItemStack stack)) {
            ItemStack item = stack.clone();
            item.editMeta(meta -> addLines(icon, meta));
            return item;
        }
        ItemStack item = ItemStack.of(icon.material());
        item.editMeta(meta -> write(icon, meta));
        return item;
    }

    private static void addLines(Icon icon, ItemMeta meta) {
        List<Component> lore = new ArrayList<>(Objects.requireNonNullElse(meta.lore(), List.of()));
        icon.lore().stream().map(PaperGuiWindow::upright).forEach(lore::add);
        meta.lore(lore);
    }

    private static void write(Icon icon, ItemMeta meta) {
        if (icon.name().equals(Component.empty())) {
            meta.setHideTooltip(true);
            return;
        }
        meta.customName(upright(icon.name()));
        meta.lore(icon.lore().stream().map(PaperGuiWindow::upright).toList());
        meta.addItemFlags(ItemFlag.values());
        if (icon.glows()) {
            meta.setEnchantmentGlintOverride(true);
        }
        if (meta instanceof SkullMeta skull && icon.type() instanceof IconType.Head(UUID uuid)) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                skull.setPlayerProfile(player.getPlayerProfile());
            }
        }
    }

    // a client draws an item's name and lore in italics unless the style turns it off
    private static Component upright(Component text) {
        return text.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
}
