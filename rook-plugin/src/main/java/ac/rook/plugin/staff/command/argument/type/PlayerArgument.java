/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.argument.type;

import ac.rook.plugin.staff.command.argument.CommandArgument;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record PlayerArgument(String name, boolean required) implements CommandArgument<PlayerArgument.Target> {

    @Override
    public PlayerArgument optional() {
        return new PlayerArgument(name, false);
    }

    @Override
    public Optional<Target> parse(String word, Server server) {
        Player online = online(word, server);
        return Optional.of(new Target(online != null ? online.getName() : word, online));
    }

    @Override
    public List<String> suggestions(Server server) {
        List<String> names = new ArrayList<>();
        server.getOnlinePlayers().forEach(player -> names.add(player.getName()));
        return names;
    }

    private static @Nullable Player online(String word, Server server) {
        Player byName = server.getPlayerExact(word);
        if (byName != null) {
            return byName;
        }
        try {
            return server.getPlayer(UUID.fromString(word));
        } catch (IllegalArgumentException notUuid) {
            return null;
        }
    }

    public record Target(String name, @Nullable Player online) {}
}
