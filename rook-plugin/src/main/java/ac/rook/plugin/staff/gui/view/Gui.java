/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.view;

import ac.rook.core.config.message.gui.GuiText;
import ac.rook.plugin.staff.gui.view.slot.Slots;
import net.kyori.adventure.text.Component;
import org.bukkit.permissions.Permissible;

// one GUI of one viewer, so what they choose in it is stored in its fields
public interface Gui<V> {

    String permission();

    default boolean allows(Permissible viewer) {
        return viewer.hasPermission(permission());
    }

    Component title(GuiText text);

    int rows();

    // read again every second while it is open
    default boolean live() {
        return false;
    }

    // off the server's threads, as the GUI opens and at each refresh
    V load() throws Exception;

    // on the viewer's thread, after each read and each click
    void show(V values, Slots slots);
}
