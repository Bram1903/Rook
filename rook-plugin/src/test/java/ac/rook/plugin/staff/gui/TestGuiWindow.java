/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui;

import ac.rook.plugin.staff.gui.paper.GuiWindow;
import ac.rook.plugin.staff.gui.view.slot.Icon;
import ac.rook.plugin.text.Placeholders;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.InventoryView;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

final class TestGuiWindow implements GuiWindow {

    private final Map<Inventory, Map<Integer, Icon>> painted = new HashMap<>();
    private final Consumer<InventoryCloseEvent> closing;
    private String title = "";
    private @Nullable Inventory open;
    private @Nullable Player viewer;

    TestGuiWindow(Consumer<InventoryCloseEvent> closing) {
        this.closing = closing;
    }

    @Override
    public Inventory create(InventoryHolder gui, int size, Component title) {
        this.title = Placeholders.plain(title);
        Inventory inventory = proxy(Inventory.class, method -> method.equals("getHolder") ? gui : null);
        painted.put(inventory, new HashMap<>());
        return inventory;
    }

    @Override
    public void paint(Inventory inventory, int slot, Icon icon) {
        painted.get(inventory).put(slot, icon);
    }

    @Override
    public boolean open(Player viewer, Inventory inventory) {
        replace();
        this.viewer = viewer;
        open = inventory;
        return true;
    }

    @Override
    public void close(Player viewer) {
        replace();
    }

    @Override
    public boolean onViewerThread(Player viewer) {
        return true;
    }

    // as the viewer or another plugin closes it
    void replace() {
        if (open != null) {
            InventoryCloseEvent event = new InventoryCloseEvent(view());
            open = null;
            closing.accept(event);
        }
    }

    boolean isOpen() {
        return open != null;
    }

    String title() {
        return title;
    }

    String name(int slot) {
        return Placeholders.plain(icon(slot).name());
    }

    List<String> lore(int slot) {
        return icon(slot).lore().stream().map(Placeholders::plain).toList();
    }

    InventoryClickEvent click(int slot, ClickType type) {
        return new InventoryClickEvent(view(), InventoryType.SlotType.CONTAINER, slot, type, InventoryAction.UNKNOWN);
    }

    InventoryDragEvent drag() {
        return new InventoryDragEvent(view(), null, null, false, Map.of());
    }

    private Icon icon(int slot) {
        return painted.get(open).get(slot);
    }

    private InventoryView view() {
        Inventory top = open;
        return proxy(InventoryView.class, method -> switch (method) {
            case "getTopInventory", "getInventory" -> top;
            case "getPlayer" -> viewer;
            case "convertSlot" -> 0;
            default -> null;
        });
    }

    private static <T> T proxy(Class<T> type, Function<String, @Nullable Object> call) {
        return type.cast(Proxy.newProxyInstance(
                type.getClassLoader(), new Class<?>[] {type}, (proxy, method, arguments) -> switch (method.getName()) {
                    case "equals" -> proxy == arguments[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> call.apply(method.getName());
                }));
    }
}
