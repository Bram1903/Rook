/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.paper;

import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.chat.JsonWriter;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.netty.ChannelInjector;
import ac.rook.protocol.netty.pipeline.snapshot.PluginClasses;
import ac.rook.protocol.paper.injector.ChannelListenerHolder;
import ac.rook.protocol.paper.injector.PaperInjector;
import ac.rook.protocol.paper.user.OpenConnections;
import ac.rook.protocol.paper.user.PlayerBinding;
import ac.rook.protocol.paper.user.PlayerKick;
import ac.rook.protocol.paper.user.PlayerListener;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.time.SystemTime;
import ac.rook.protocol.user.ProtocolUser;
import com.google.gson.JsonParseException;
import net.kyori.adventure.key.InvalidKeyException;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.Nullable;

import java.util.function.Predicate;
import java.util.logging.Logger;

public final class PaperProtocol {

    private static volatile @Nullable PaperProtocol started;

    private final RookProtocol protocol;
    private final PlayerBinding binding;
    private final PaperInjector injector;
    private final PlayerListener players;

    private PaperProtocol(
            RookProtocol protocol, PlayerBinding binding, PaperInjector injector, PlayerListener players) {
        this.protocol = protocol;
        this.binding = binding;
        this.injector = injector;
        this.players = players;
    }

    // hasClient is false for a player a plugin made, with no connection to read
    public static PaperProtocol start(JavaPlugin plugin, Predicate<Player> hasClient) {
        Server server = plugin.getServer();
        Logger logger = plugin.getLogger();
        Release release = ServerRelease.of(server.getVersion());
        ChannelListenerHolder holder = ChannelListenerHolder.find(PaperProtocol.class.getClassLoader());
        if (release == null || holder == null) {
            throw new IllegalStateException("Failed to read packets: " + server.getVersion() + " is not supported");
        }
        SystemTime time = new SystemTime();
        RookProtocol protocol = RookProtocol.load(logger, time);
        PlayerBinding binding = new PlayerBinding();
        binding.listen(protocol.events());
        OpenConnections open = OpenConnections.of(server.getOnlinePlayers(), hasClient);
        PaperInjector injector = new PaperInjector(
                holder, new ChannelInjector(protocol.connections(), release, time, new PluginClasses()));
        injector.inject();
        PlayerKick kick = new PlayerKick(plugin);
        PlayerListener players = new PlayerListener(binding, kick, hasClient, logger);
        server.getPluginManager().registerEvents(players, plugin);
        PaperProtocol paper = new PaperProtocol(protocol, binding, injector, players);
        started = paper;
        open.close(kick, logger);
        return paper;
    }

    public void stop() {
        started = null;
        protocol.stop();
        injector.uninject();
        HandlerList.unregisterAll(players);
    }

    public RookProtocol protocol() {
        return protocol;
    }

    public static @Nullable ProtocolUser user(Player player) {
        PaperProtocol paper = started;
        return paper == null ? null : paper.binding.user(player);
    }

    public static @Nullable Player player(ProtocolUser user) {
        PaperProtocol paper = started;
        return paper == null ? null : paper.binding.player(user);
    }

    public static Text text(Component component) {
        return new Text(ComponentTag.of(component));
    }

    // vanilla never sends an unknown color or an invalid key, a plugin on the recorded server may
    public static Component component(Text text) {
        try {
            return GsonComponentSerializer.gson().deserialize(new JsonWriter().write(text));
        } catch (JsonParseException | InvalidKeyException unreadable) {
            return Component.text(text.plain());
        }
    }
}
