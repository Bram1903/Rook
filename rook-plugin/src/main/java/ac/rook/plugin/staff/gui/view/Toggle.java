/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.view;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.gui.GuiText;
import ac.rook.plugin.staff.gui.view.slot.Icon;
import ac.rook.plugin.staff.gui.view.slot.Slot;
import ac.rook.plugin.text.Placeholders;
import org.bukkit.Material;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

// a slot that a click turns on or off. <rk_state> in the name is which
public record Toggle(Material material, Message name, Message info) {

    // a toggle that names the plugin that stopped it, if one did
    public Slot slot(boolean on, GuiText text, String permission, Supplier<Optional<String>> toggle) {
        return Slot.of(icon(on, text)).onClick(permission, click -> {
            toggle.get()
                    .map(plugin -> Placeholders.message(text.controls().stopped(), "plugin", plugin))
                    .ifPresent(click.viewer()::sendMessage);
            click.refresh();
        });
    }

    public Slot slot(boolean on, GuiText text, Runnable toggle) {
        return Slot.of(icon(on, text)).onClick(click(toggle));
    }

    private Icon icon(boolean on, GuiText text) {
        Message state = on ? text.controls().enabled() : text.controls().disabled();
        return Icon.of(
                        on ? material : Material.GRAY_DYE,
                        Placeholders.message(name, Placeholders.tag("state", Placeholders.message(state))))
                .line(info)
                .gap()
                .line(text.controls().toggle())
                .glowing(on);
    }

    private static Consumer<Click> click(Runnable toggle) {
        return click -> {
            toggle.run();
            click.refresh();
        };
    }
}
