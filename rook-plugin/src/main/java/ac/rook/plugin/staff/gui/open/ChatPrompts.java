/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.open;

import ac.rook.plugin.text.Placeholders;
import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

final class ChatPrompts implements Listener {

    // a later message is meant for the chat
    private static final long PENDING_NANOS = TimeUnit.MINUTES.toNanos(1);

    private final BiConsumer<Player, Runnable> scheduler;
    private final LongSupplier clock;
    private final Map<UUID, Prompt> pending = new ConcurrentHashMap<>();

    ChatPrompts(BiConsumer<Player, Runnable> scheduler, LongSupplier clock) {
        this.scheduler = scheduler;
        this.clock = clock;
    }

    void prompt(Player player, Consumer<String> typed) {
        pending.put(player.getUniqueId(), new Prompt(clock.getAsLong(), typed));
    }

    void drop(Player player) {
        pending.remove(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        Prompt prompt = pending.remove(player.getUniqueId());
        if (prompt == null || clock.getAsLong() - prompt.nanos() > PENDING_NANOS) {
            return;
        }
        event.setCancelled(true);
        String typed = Placeholders.plain(event.originalMessage()).strip();
        scheduler.accept(player, () -> prompt.typed().accept(typed));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        drop(event.getPlayer());
    }

    private record Prompt(long nanos, Consumer<String> typed) {}
}
