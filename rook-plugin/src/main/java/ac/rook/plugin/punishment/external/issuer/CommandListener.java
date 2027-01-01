/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.punishment.external.issuer;

import ac.rook.plugin.punishment.CommandOwner;
import org.bukkit.Server;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.server.RemoteServerCommandEvent;
import org.bukkit.event.server.ServerCommandEvent;

public final class CommandListener implements Listener {

    private final Server server;
    private final RunningCommand running;

    public CommandListener(Server server, RunningCommand running) {
        this.server = server;
        this.running = running;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        typed(event.getPlayer(), event.getMessage(), event.isCancelled());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onServerCommand(ServerCommandEvent event) {
        typed(event.getSender(), event.getCommand(), event.isCancelled());
    }

    // Bukkit does not call it for a listener of ServerCommandEvent, though it extends that event
    @EventHandler(priority = EventPriority.MONITOR)
    public void onRemoteCommand(RemoteServerCommandEvent event) {
        typed(event.getSender(), event.getCommand(), event.isCancelled());
    }

    private void typed(CommandSender sender, String typed, boolean cancelled) {
        String command = typed.startsWith("/") ? typed.substring(1) : typed;
        Command found = CommandOwner.find(server, command);
        if (cancelled || found == null || !found.testPermissionSilent(sender)) {
            running.ended();
            return;
        }
        running.started(new Issuer(sender.getName(), sender instanceof Player), CommandOwner.of(found), command);
    }
}
