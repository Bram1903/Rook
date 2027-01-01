/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.open;

import ac.rook.core.config.message.Message;
import ac.rook.plugin.staff.gui.view.Click;
import ac.rook.plugin.staff.gui.view.Gui;
import org.bukkit.entity.Player;

import java.util.function.Consumer;

record GuiClick(GuiSession session, OpenGui<?> gui) implements Click {

    @Override
    public Player viewer() {
        return session.viewer();
    }

    @Override
    public void open(Gui<?> next) {
        session.open(next);
    }

    @Override
    public void back() {
        session.back();
    }

    @Override
    public void close() {
        session.close();
    }

    @Override
    public void refresh() {
        gui.refresh();
    }

    @Override
    public void work(Runnable work, Runnable then) {
        gui.work(work, then);
    }

    @Override
    public void prompt(Message question, Consumer<String> typed) {
        session.prompt(question, typed);
    }
}
