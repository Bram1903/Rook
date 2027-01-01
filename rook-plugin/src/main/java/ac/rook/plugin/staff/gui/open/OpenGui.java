/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.open;

import ac.rook.core.RookLogger;
import ac.rook.core.config.message.gui.GuiText;
import ac.rook.plugin.staff.gui.paper.GuiSound;
import ac.rook.plugin.staff.gui.paper.GuiWindow;
import ac.rook.plugin.staff.gui.view.Gui;
import ac.rook.plugin.staff.gui.view.slot.Icon;
import ac.rook.plugin.staff.gui.view.slot.Slot;
import ac.rook.plugin.staff.gui.view.slot.Slots;
import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.Optional;

// on the viewer's thread, except for the read
final class OpenGui<V> implements InventoryHolder {

    @Getter(AccessLevel.PACKAGE)
    private final GuiSession session;

    private final Gui<V> gui;
    private final GuiWindow window;
    private final Icon[] painted;
    private final Inventory inventory;
    private LoadStatus<V> loading = new LoadStatus.Pending<>();
    private int reads;
    private Slots slots;
    private boolean opened;

    OpenGui(GuiSession session, Gui<V> gui, GuiWindow window) {
        Slots slots = new Slots(session.viewer(), session.text(), gui.rows());

        this.session = session;
        this.gui = gui;
        this.window = window;
        this.painted = new Icon[slots.size()];
        this.inventory = window.create(this, slots.size(), gui.title(session.text()));
        this.slots = slots;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    void open() {
        opened = true;
        draw();
        if (!window.open(session.viewer(), inventory)) {
            session.closed(this);
        } else if (gui.live()) {
            session.runner().everySecond(session.viewer(), () -> session.shows(this), this::refresh);
        }
    }

    void refresh() {
        int read = ++reads;
        session.runner().load(() -> {
            LoadStatus<V> result = result();
            session.runner().run(session.viewer(), () -> received(read, result));
        });
    }

    void work(Runnable work, Runnable then) {
        session.runner().load(() -> {
            try {
                work.run();
            } catch (RuntimeException failure) {
                RookLogger.LOG.warn("Failed to finish a click in {}", name(), failure);
            }
            session.runner().run(session.viewer(), () -> {
                if (session.shows(this)) {
                    then.run();
                }
            });
        });
    }

    void clicked(int slot, ClickType type) {
        Optional<Slot.Action> action = session.shows(this)
                ? slots.at(slot).flatMap(clicked -> clicked.action(type.isRightClick()))
                : Optional.empty();
        if (action.isEmpty()) {
            return;
        }
        if (!gui.allows(session.viewer())) {
            session.close();
            return;
        }
        if (!action.get().allows(session.viewer()) || action.get().shift() && !type.isShiftClick()) {
            GuiSound.DENIED.play(session.viewer());
            return;
        }
        run(action.get());
        if (session.shows(this)) {
            GuiSound.CHANGE.play(session.viewer());
            draw();
        }
    }

    private void run(Slot.Action action) {
        try {
            action.run().accept(new GuiClick(session, this));
        } catch (RuntimeException failure) {
            RookLogger.LOG.warn("Failed to handle a click in {}", name(), failure);
        }
    }

    private LoadStatus<V> result() {
        try {
            return new LoadStatus.Done<>(gui.load());
        } catch (Exception failure) {
            RookLogger.LOG.warn("Failed to read {}", name(), failure);
            return new LoadStatus.Failed<>();
        }
    }

    private void received(int read, LoadStatus<V> result) {
        // a later refresh has newer values
        if (read != reads) {
            return;
        }
        loading = result;
        if (opened && session.shows(this)) {
            draw();
        }
    }

    private void draw() {
        slots = drawn();
        for (int slot = 0; slot < painted.length; slot++) {
            Icon icon = slots.icon(slot);
            if (!icon.equals(painted[slot])) {
                painted[slot] = icon;
                window.paint(inventory, slot, icon);
            }
        }
    }

    private Slots drawn() {
        try {
            return drawn(loading);
        } catch (RuntimeException failure) {
            RookLogger.LOG.warn("Failed to show {}", name(), failure);
            return drawn(new LoadStatus.Failed<>());
        }
    }

    private Slots drawn(LoadStatus<V> loading) {
        GuiText text = session.text();
        Slots drawn = new Slots(session.viewer(), text, gui.rows());
        switch (loading) {
            case LoadStatus.Pending<V> _ ->
                drawn.middle(Icon.of(Material.CLOCK, text.controls().loading()));
            case LoadStatus.Failed<V> _ ->
                drawn.middle(Icon.of(Material.BARRIER, text.controls().failed()));
            case LoadStatus.Done<V>(V values) -> gui.show(values, drawn);
        }
        drawn.back(session.first());
        return drawn;
    }

    private String name() {
        return gui.getClass().getSimpleName();
    }
}
