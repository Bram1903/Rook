/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public final class TestServer {

    private final List<TestSender> online = new ArrayList<>();
    private final Server server = (Server) Proxy.newProxyInstance(
            Server.class.getClassLoader(),
            new Class<?>[] {Server.class},
            (_, method, arguments) -> switch (method.getName()) {
                case "getName" -> "Paper";
                case "getMinecraftVersion" -> "1.21.11";
                case "getPlayerExact" -> find(sender -> sender.name().equalsIgnoreCase((String) arguments[0]));
                case "getPlayer" -> find(sender -> sender.uniqueId().equals(arguments[0]));
                case "getOnlinePlayers" ->
                    online.stream().map(TestSender::player).toList();
                default -> null;
            });

    public TestSender join(String name, String... permissions) {
        return join(TestSender.player(name, permissions));
    }

    public TestSender join(TestSender player) {
        online.add(player);
        return player;
    }

    public Server server() {
        return server;
    }

    private Player find(Predicate<TestSender> matches) {
        return online.stream()
                .filter(matches)
                .map(TestSender::player)
                .findFirst()
                .orElse(null);
    }
}
