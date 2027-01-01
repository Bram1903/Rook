/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.open;

import ac.rook.core.RookLogger;
import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.gui.GuiText;
import ac.rook.plugin.staff.gui.paper.GuiSound;
import ac.rook.plugin.staff.gui.view.Gui;
import ac.rook.plugin.text.Placeholders;
import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;

// on the viewer's thread
final class GuiSession {

    private static final String CANCEL = "cancel";

    @Getter(AccessLevel.PACKAGE)
    private final GuiRunner runner;

    @Getter(AccessLevel.PACKAGE)
    private final Player viewer;

    private final Deque<Gui<?>> guis = new ArrayDeque<>();
    private @Nullable OpenGui<?> current;
    private boolean ended;

    GuiSession(GuiRunner runner, Player viewer) {
        this.runner = runner;
        this.viewer = viewer;
    }

    GuiText text() {
        return runner.text();
    }

    boolean first() {
        return guis.size() == 1;
    }

    // false while it waits for a chat message
    boolean showing() {
        return current != null;
    }

    boolean shows(OpenGui<?> gui) {
        return !ended && current == gui;
    }

    void open(Gui<?> gui) {
        if (!gui.allows(viewer)) {
            GuiSound.DENIED.play(viewer);
            if (guis.isEmpty()) {
                viewer.sendMessage(Placeholders.message(text().controls().locked()));
                end();
            }
            return;
        }
        GuiSound.OPEN.play(viewer);
        guis.push(gui);
        show();
    }

    void back() {
        guis.pop();
        if (guis.isEmpty()) {
            close();
            return;
        }
        GuiSound.BACK.play(viewer);
        show();
    }

    void close() {
        GuiSound.CLOSE.play(viewer);
        end();
        closeInventory();
    }

    void prompt(Message question, Consumer<String> typed) {
        current = null;
        closeInventory();
        viewer.sendMessage(Placeholders.message(question));
        viewer.sendMessage(Placeholders.message(text().controls().cancel()));
        runner.prompts().prompt(viewer, text -> typed(text, typed));
    }

    // the viewer closed it, or another plugin did
    void closed(OpenGui<?> gui) {
        if (shows(gui)) {
            end();
        }
    }

    void end() {
        ended = true;
        current = null;
        runner.ended(this);
    }

    // Bukkit does not let an inventory open or close while the server still handles the click
    private void show() {
        Gui<?> gui = guis.element();
        if (!gui.allows(viewer)) {
            close();
            return;
        }
        OpenGui<?> next = new OpenGui<>(this, gui, runner.window());
        current = next;
        next.refresh();
        runner.run(viewer, () -> {
            if (shows(next)) {
                next.open();
            }
        });
    }

    private void closeInventory() {
        runner.run(viewer, () -> runner.window().close(viewer));
    }

    private void typed(String text, Consumer<String> typed) {
        if (ended) {
            return;
        }
        if (!guis.element().allows(viewer)) {
            close();
            return;
        }
        if (!text.equalsIgnoreCase(CANCEL)) {
            try {
                typed.accept(text);
            } catch (RuntimeException failure) {
                RookLogger.LOG.warn("Failed to handle the chat input of {}", viewer.getName(), failure);
            }
        }
        if (!ended && current == null) {
            show();
        }
    }
}
