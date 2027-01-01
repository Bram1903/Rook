/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.punishment;

import ac.rook.plugin.punishment.external.ExternalPunishment;
import org.bukkit.Server;
import org.bukkit.command.Command;
import org.bukkit.command.PluginIdentifiableCommand;
import org.jspecify.annotations.Nullable;

// whose a typed command is: a plugin's, or the server's own
public final class CommandOwner {

    private CommandOwner() {}

    // by its label, which may name its owner as in minecraft:ban or be an alias
    public static @Nullable Command find(Server server, String typed) {
        String command = typed.startsWith("/") ? typed.substring(1) : typed;
        return server.getCommandMap().getCommand(command.split(" ", 2)[0]);
    }

    public static String of(Command command) {
        return command instanceof PluginIdentifiableCommand ofPlugin
                ? ofPlugin.getPlugin().getName()
                : ExternalPunishment.SERVER;
    }
}
