/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command;

import io.papermc.paper.threadedregions.scheduler.EntityScheduler;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class TestSender implements InvocationHandler {

    private final String name;
    private final UUID uniqueId;
    private final Set<String> permissions;
    private final List<String> messages = new CopyOnWriteArrayList<>();
    private final List<String> kicks = new CopyOnWriteArrayList<>();
    private final List<Consumer<Object>> repeating = new CopyOnWriteArrayList<>();
    private final CommandSender sender;
    private volatile boolean left;

    private TestSender(String name, UUID uniqueId, Class<? extends CommandSender> type, String... permissions) {
        this.name = name;
        this.uniqueId = uniqueId;
        this.permissions = new HashSet<>(Set.of(permissions));
        this.sender = (CommandSender) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, this);
    }

    public static TestSender console(String... permissions) {
        return new TestSender("CONSOLE", idOf("CONSOLE"), ConsoleCommandSender.class, permissions);
    }

    public static TestSender player(String name, String... permissions) {
        return player(name, idOf(name), permissions);
    }

    public static TestSender player(String name, UUID uniqueId, String... permissions) {
        return new TestSender(name, uniqueId, Player.class, permissions);
    }

    public CommandSender sender() {
        return sender;
    }

    public Player player() {
        return (Player) sender;
    }

    // what runs every second for them
    public void second() {
        repeating.forEach(task -> task.accept(null));
    }

    public UUID uniqueId() {
        return uniqueId;
    }

    public String name() {
        return name;
    }

    public List<String> messages() {
        return messages;
    }

    public void leave() {
        left = true;
    }

    public void revoke(String permission) {
        permissions.remove(permission);
    }

    public List<String> kicks() {
        return kicks;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Object invoke(Object proxy, Method method, Object[] arguments) {
        return switch (method.getName()) {
            case "getName" -> name;
            case "getUniqueId" -> uniqueId;
            case "hasPermission" -> arguments[0] instanceof String permission && permissions.contains(permission);
            case "sendMessage" -> {
                if (arguments[arguments.length - 1] instanceof Component message) {
                    messages.add(plain(message));
                }
                yield null;
            }
            case "kick" -> {
                kicks.add(plain((Component) arguments[0]));
                yield null;
            }
            case "isConnected" -> !left;
            case "getScheduler" -> scheduler();
            case "equals" -> proxy == arguments[0];
            case "hashCode" -> System.identityHashCode(proxy);
            case "toString" -> name;
            default -> method.getReturnType() == boolean.class ? false : null;
        };
    }

    @SuppressWarnings("unchecked")
    private EntityScheduler scheduler() {
        return (EntityScheduler) Proxy.newProxyInstance(
                EntityScheduler.class.getClassLoader(),
                new Class<?>[] {EntityScheduler.class},
                (_, method, arguments) -> {
                    if (method.getName().equals("run")) {
                        ((Consumer<Object>) arguments[1]).accept(null);
                    } else if (method.getName().equals("runAtFixedRate")) {
                        repeating.add((Consumer<Object>) arguments[1]);
                    }
                    return null;
                });
    }

    private static UUID idOf(String name) {
        return UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8));
    }

    private static String plain(Component message) {
        return PlainTextComponentSerializer.plainText().serialize(message);
    }
}
