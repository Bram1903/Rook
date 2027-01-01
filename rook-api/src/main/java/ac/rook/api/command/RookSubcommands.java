/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.command;

import ac.rook.api.RookRegistration;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

/**
 * The subcommands of {@code /rook}.
 *
 * <p>Safe from any thread. Register subcommands in {@code onEnable}, because the server builds its commands after all
 * plugins are enabled.
 *
 * {@snippet :
 * rook.subcommands().register(plugin, Commands.literal("matches")
 *         .requires(source -> source.getSender().hasPermission("matches.list"))
 *         .executes(context -> list(context.getSource().getSender()))
 *         .build(), "Lists the running matches");
 * }
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookSubcommands {

    /**
     * Registers a subcommand made with Paper's {@link io.papermc.paper.command.brigadier.Commands}. Its literal is the
     * word after {@code /rook}. Only who passes its {@code requires} can see and run it.
     *
     * @param plugin the plugin the subcommand belongs to
     * @param command the subcommand
     * @param description a short description, shown in the list of {@code /rook}
     * @return the registration. Closing it removes the subcommand
     * @throws IllegalArgumentException if the word is already taken
     * @throws IllegalStateException if the plugin is not enabled or the server has already built its commands
     * @since 1.0.0
     */
    RookRegistration register(Plugin plugin, LiteralCommandNode<CommandSourceStack> command, String description);
}
