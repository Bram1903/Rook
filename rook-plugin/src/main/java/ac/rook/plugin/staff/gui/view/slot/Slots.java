/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.view.slot;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.gui.ControlsText;
import ac.rook.core.config.message.gui.GuiText;
import ac.rook.plugin.staff.gui.view.Click;
import ac.rook.plugin.staff.gui.view.Pages;
import lombok.Getter;
import org.bukkit.Material;
import org.bukkit.permissions.Permissible;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public final class Slots {

    public static final int ROW = 9;
    public static final int LIST_ROWS = 6;
    public static final int FILTER = 45;
    public static final int ORDER = 53;

    private static final int BACK = 0;
    private static final int SUBJECT = 4;
    private static final int MIDDLE = 22;
    private static final int PREVIOUS_PAGE = 48;
    private static final int PAGE = 49;
    private static final int NEXT_PAGE = 50;
    private static final int LIST_COLUMNS = 7;

    private final Permissible viewer;

    @Getter
    private final GuiText text;

    private final Slot[] slots;

    public Slots(Permissible viewer, GuiText text, int rows) {
        this.viewer = viewer;
        this.text = text;
        this.slots = new Slot[rows * ROW];
    }

    public int size() {
        return slots.length;
    }

    public Optional<Slot> at(int slot) {
        return slot >= 0 && slot < slots.length ? Optional.ofNullable(slots[slot]) : Optional.empty();
    }

    public Icon icon(int slot) {
        return at(slot).map(Slot::icon).orElse(Icon.BACKGROUND);
    }

    public boolean allows(String permission) {
        return viewer.hasPermission(permission);
    }

    public void set(int index, Slot slot) {
        slots[index] =
                slot.locked(viewer) ? Slot.of(slot.icon().locked(text.controls())) : slot.withHint(text.controls());
    }

    public void back(boolean first) {
        ControlsText controls = text.controls();
        set(
                BACK,
                first
                        ? Slot.of(Icon.of(Material.BARRIER, controls.close())).onClick(Click::close)
                        : Slot.of(Icon.of(Material.ARROW, controls.back())).onClick(Click::back));
    }

    public void subject(Icon icon) {
        set(SUBJECT, Slot.of(icon));
    }

    public void middle(Icon icon) {
        set(MIDDLE, Slot.of(icon));
    }

    public <T> void list(List<T> entries, Pages pages, Message empty, Function<T, Slot> slot) {
        if (entries.isEmpty()) {
            middle(Icon.of(Material.LIGHT_GRAY_STAINED_GLASS_PANE, empty));
        }
        List<T> shown = pages.shown(entries);
        for (int index = 0; index < shown.size(); index++) {
            int row = index / LIST_COLUMNS + 1;
            set(row * ROW + index % LIST_COLUMNS + 1, slot.apply(shown.get(index)));
        }
        turns(pages, pages.count(entries));
    }

    private void turns(Pages pages, int count) {
        if (count == 1) {
            return;
        }
        ControlsText controls = text.controls();
        String page = Integer.toString(pages.page() + 1);
        set(PAGE, Slot.of(Icon.of(Material.BOOK, controls.page(), "page", page, "pages", Integer.toString(count))));
        if (pages.page() > 0) {
            set(PREVIOUS_PAGE, turn(controls.previousPage(), pages, -1));
        }
        if (pages.page() < count - 1) {
            set(NEXT_PAGE, turn(controls.nextPage(), pages, 1));
        }
    }

    private static Slot turn(Message name, Pages pages, int by) {
        return Slot.of(Icon.of(Material.SPECTRAL_ARROW, name)).onClick(_ -> pages.turn(by));
    }
}
