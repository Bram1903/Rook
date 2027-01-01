/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui;

import ac.rook.core.config.ConfigHolder;
import ac.rook.plugin.api.TestPlugin;
import ac.rook.plugin.staff.command.TestSender;
import ac.rook.plugin.staff.gui.open.GuiRunner;
import ac.rook.plugin.staff.gui.view.Gui;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.chat.SignedMessage;
import net.kyori.adventure.text.Component;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.player.PlayerQuitEvent;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Set;

public final class GuiTester {

    private final TestSender viewer;
    private final TestGuiWindow window = new TestGuiWindow(this::call);
    private final GuiRunner runner;
    private long nanos;

    public GuiTester(ConfigHolder config, TestSender viewer) {
        this.viewer = viewer;
        this.runner = new GuiRunner(new TestPlugin("Rook").plugin(), config, window, Runnable::run, () -> nanos);
    }

    public void open(Gui<?> gui) {
        runner.open(viewer.player(), gui);
    }

    public TestGuiWindow shown() {
        return window;
    }

    public GuiRunner runner() {
        return runner;
    }

    public void advanceTo(long nanos) {
        this.nanos = nanos;
    }

    // true where the GUI cancelled it
    public boolean click(int slot, ClickType type) {
        return cancels(window.click(slot, type));
    }

    public boolean drag() {
        return cancels(window.drag());
    }

    public boolean chat(String text) {
        Component message = Component.text(text);
        return cancels(new AsyncChatEvent(
                true, viewer.player(), Set.of(), (_, _, shown, _) -> shown, message, message, signed(text)));
    }

    public void quit() {
        window.replace();
        call(new PlayerQuitEvent(viewer.player(), Component.empty(), PlayerQuitEvent.QuitReason.DISCONNECTED));
    }

    private boolean cancels(Event event) {
        call(event);
        return ((Cancellable) event).isCancelled();
    }

    void call(Event event) {
        for (Listener listener : runner.listeners()) {
            for (Method method : listener.getClass().getMethods()) {
                if (method.isAnnotationPresent(EventHandler.class) && method.getParameterTypes()[0].isInstance(event)) {
                    invoke(listener, method, event);
                }
            }
        }
    }

    private static void invoke(Listener listener, Method method, Event event) {
        try {
            method.setAccessible(true);
            method.invoke(listener, event);
        } catch (InvocationTargetException | IllegalAccessException failure) {
            throw new AssertionError(failure);
        }
    }

    private static SignedMessage signed(String text) {
        return SignedMessage.system(text, Component.text(text));
    }
}
