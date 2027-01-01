/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api;

import io.papermc.paper.threadedregions.scheduler.AsyncScheduler;
import io.papermc.paper.threadedregions.scheduler.GlobalRegionScheduler;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Server;
import org.bukkit.command.CommandMap;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class TestPlugin {

    private final List<String> commands = new CopyOnWriteArrayList<>();
    private final Plugin plugin;
    private boolean enabled = true;

    public TestPlugin(String name) {
        Server server = proxy(Server.class, (method, arguments) -> switch (method) {
            case "getAsyncScheduler" -> proxy(AsyncScheduler.class, (_, task) -> run(task[1]));
            case "getGlobalRegionScheduler" -> proxy(GlobalRegionScheduler.class, (_, task) -> run(task[1]));
            case "dispatchCommand" -> commands.add((String) arguments[1]);
            case "getCommandMap" -> proxy(CommandMap.class, (_, _) -> null); // knows no command
            default -> null;
        });
        this.plugin = proxy(Plugin.class, (method, _) -> switch (method) {
            case "getName", "toString" -> name;
            case "getServer" -> server;
            case "isEnabled" -> enabled;
            default -> null;
        });
    }

    public Plugin plugin() {
        return plugin;
    }

    void disable() {
        enabled = false;
    }

    public List<String> commands() {
        return commands;
    }

    @SuppressWarnings("unchecked")
    private static Object run(Object task) {
        if (task instanceof Runnable runnable) {
            runnable.run();
        } else {
            ((Consumer<ScheduledTask>) task).accept(null);
        }
        return null;
    }

    private static <T> T proxy(Class<T> type, MethodCall call) {
        return type.cast(Proxy.newProxyInstance(
                type.getClassLoader(), new Class<?>[] {type}, (proxy, method, arguments) -> switch (method.getName()) {
                    case "equals" -> proxy == arguments[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> call.run(method.getName(), arguments == null ? new Object[0] : arguments);
                }));
    }

    @FunctionalInterface
    private interface MethodCall {

        Object run(String method, Object[] arguments);
    }
}
