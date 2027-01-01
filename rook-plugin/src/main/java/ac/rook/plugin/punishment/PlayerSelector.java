/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.punishment;

import org.bukkit.Server;
import org.bukkit.command.Command;
import org.bukkit.command.FormattedCommandAlias;
import org.bukkit.command.PluginIdentifiableCommand;

import java.util.UUID;

// one player by their UUID, for the server's own commands
final class PlayerSelector {

    private PlayerSelector() {}

    // the server's own kick takes no UUID and its ban bans a player of that name, and both read a selector. A plugin's
    // command and an alias of commands.yml, which may run one, keep the UUID
    static String fill(Server server, String command, UUID player) {
        Command found = CommandOwner.find(server, command);
        if (found == null || found instanceof PluginIdentifiableCommand || found instanceof FormattedCommandAlias) {
            return command;
        }
        return command.replace(player.toString(), of(player));
    }

    static String of(UUID player) {
        long most = player.getMostSignificantBits();
        long least = player.getLeastSignificantBits();
        return "@a[nbt={UUID:[I;" + (int) (most >> Integer.SIZE) + "," + (int) most + ","
                + (int) (least >> Integer.SIZE) + "," + (int) least + "]},limit=1]";
    }
}
