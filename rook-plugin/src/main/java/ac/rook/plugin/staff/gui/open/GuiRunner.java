/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.open;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.gui.GuiText;
import ac.rook.core.player.client.tick.rate.TickRate;
import ac.rook.plugin.runtime.PacketClock;
import ac.rook.plugin.runtime.Services;
import ac.rook.plugin.staff.gui.paper.GuiWindow;
import ac.rook.plugin.staff.gui.paper.PaperGuiWindow;
import ac.rook.plugin.staff.gui.view.Gui;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

@Getter(AccessLevel.PACKAGE)
public final class GuiRunner {

    private final Plugin plugin;
    private final ConfigHolder config;
    private final GuiWindow window;
    private final Executor reads;
    private final ChatPrompts prompts;
    private final Map<UUID, GuiSession> sessions = new ConcurrentHashMap<>();

    public GuiRunner(Plugin plugin, ConfigHolder config, GuiWindow window, Executor reads, LongSupplier clock) {
        this.plugin = plugin;
        this.config = config;
        this.window = window;
        this.reads = reads;
        this.prompts = new ChatPrompts(this::run, clock);
    }

    public static GuiRunner start(Services rook) {
        GuiRunner guis = onPaper(rook.plugin(), rook.config());
        guis.listeners().forEach(rook.lifecycle()::listen);
        return rook.lifecycle().started(guis, GuiRunner::closeAll);
    }

    private static GuiRunner onPaper(Plugin plugin, ConfigHolder config) {
        Executor reads = read -> Thread.ofVirtual().name("Rook GUI").start(read);
        return new GuiRunner(plugin, config, new PaperGuiWindow(), reads, PacketClock::nanos);
    }

    public static boolean isGui(Inventory inventory) {
        return inventory.getHolder(false) instanceof OpenGui<?>;
    }

    public List<Listener> listeners() {
        return List.of(new GuiListener(this), prompts);
    }

    // on the viewer's thread
    public void open(Player viewer, Gui<?> gui) {
        end(viewer);
        GuiSession session = new GuiSession(this, viewer);
        sessions.put(viewer.getUniqueId(), session);
        session.open(gui);
    }

    // before Rook is disabled, since nothing cancels a click in a GUI after it
    public void closeAll() {
        for (GuiSession session : List.copyOf(sessions.values())) {
            boolean showing = session.showing();
            session.end();
            if (showing && window.onViewerThread(session.viewer())) {
                window.close(session.viewer());
            }
        }
    }

    GuiText text() {
        return config.current().messages().gui();
    }

    void load(Runnable read) {
        reads.execute(read);
    }

    void run(Player viewer, Runnable task) {
        if (plugin.isEnabled()) {
            viewer.getScheduler().run(plugin, _ -> task.run(), null);
        }
    }

    void everySecond(Player viewer, BooleanSupplier shown, Runnable task) {
        Consumer<ScheduledTask> repeated = scheduled -> {
            if (shown.getAsBoolean()) {
                task.run();
            } else {
                scheduled.cancel();
            }
        };
        viewer.getScheduler()
                .runAtFixedRate(plugin, repeated, null, TickRate.TICKS_PER_SECOND, TickRate.TICKS_PER_SECOND);
    }

    void end(Player viewer) {
        prompts.drop(viewer);
        GuiSession session = sessions.get(viewer.getUniqueId());
        if (session != null) {
            session.end();
        }
    }

    void ended(GuiSession session) {
        sessions.remove(session.viewer().getUniqueId(), session);
    }
}
