/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.view;

import lombok.Getter;

import java.util.List;

public final class Pages {

    static final int SIZE = 28;

    @Getter
    private int page;

    public void first() {
        page = 0;
    }

    public void goTo(int entry) {
        page = entry / SIZE;
    }

    public <T> List<T> shown(List<T> entries) {
        page = Math.clamp(page, 0, count(entries) - 1);
        int from = page * SIZE;
        return entries.subList(from, Math.min(from + SIZE, entries.size()));
    }

    public int count(List<?> entries) {
        return Math.max(1, Math.ceilDiv(entries.size(), SIZE));
    }

    public void turn(int pages) {
        page += pages;
    }
}
