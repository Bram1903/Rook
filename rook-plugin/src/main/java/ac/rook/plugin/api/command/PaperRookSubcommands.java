/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.command;

import ac.rook.api.RookRegistration;
import ac.rook.api.command.RookSubcommands;
import ac.rook.plugin.api.registration.Registrations;
import ac.rook.plugin.staff.command.CommandRegistry;
import ac.rook.plugin.staff.command.PluginCommand;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.plugin.Plugin;

public final class PaperRookSubcommands implements RookSubcommands {

    private final Registrations registrations;
    private final CommandRegistry commands;
    private final Runnable removed;

    public PaperRookSubcommands(Registrations registrations, CommandRegistry commands, Runnable removed) {
        this.registrations = registrations;
        this.commands = commands;
        this.removed = removed;
    }

    @Override
    public RookRegistration register(
            Plugin plugin, LiteralCommandNode<CommandSourceStack> command, String description) {
        PluginCommand added = new PluginCommand(command, description);
        return registrations.register(plugin, () -> commands.add(added), () -> {
            commands.remove(added);
            removed.run();
        });
    }
}
