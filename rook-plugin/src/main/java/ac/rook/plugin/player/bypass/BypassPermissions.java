/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.player.bypass;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.exemption.Exemption;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.request.Ending;
import ac.rook.plugin.api.request.PluginRequester;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.ObjLongConsumer;
import java.util.stream.Collectors;

public final class BypassPermissions implements Listener {

    private final Plugin plugin;
    private final ConfigHolder config;
    private final BypassNodes nodes;
    private final BiConsumer<Player, ObjLongConsumer<RookPlayer>> players;
    private final BiPredicate<RookPlayer, Exemption> announced;

    public BypassPermissions(
            Plugin plugin,
            ConfigHolder config,
            BypassNodes nodes,
            BiConsumer<Player, ObjLongConsumer<RookPlayer>> players,
            BiPredicate<RookPlayer, Exemption> announced) {
        this.plugin = plugin;
        this.config = config;
        this.nodes = nodes;
        this.players = players;
        this.announced = announced;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        update(event.getPlayer());
    }

    @EventHandler
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        update(event.getPlayer());
    }

    public void refresh() {
        plugin.getServer().getOnlinePlayers().forEach(this::refresh);
    }

    public void refresh(UUID uuid) {
        Player player = plugin.getServer().getPlayer(uuid);
        if (player != null) {
            refresh(player);
        }
    }

    void refresh(Player player) {
        player.getScheduler().run(plugin, _ -> update(player), null);
    }

    private void update(Player bukkit) {
        List<Exemption> granted = config.current().bypassPermissions()
                ? nodes.exemptions(new PluginRequester(plugin), bukkit.getEffectivePermissions())
                : List.of();
        players.accept(bukkit, (player, nanos) -> replace(player, granted, nanos));
    }

    private void replace(RookPlayer player, List<Exemption> granted, long nanos) {
        List<Exemption> before = player.exemptions().active(nanos).stream()
                .filter(exemption -> PluginRequester.pluginOf(exemption).equals(plugin))
                .filter(BypassNodes::granted)
                .toList();
        Ending end = Ending.by(new PluginRequester(plugin));
        without(before, granted).forEach(exemption -> player.exemptions().end(exemption, end, nanos));
        without(granted, before).stream()
                .filter(exemption -> announced.test(player, exemption))
                .forEach(exemption -> player.exemptions().start(exemption, nanos));
    }

    private static List<Exemption> without(List<Exemption> exemptions, List<Exemption> others) {
        Set<String> nodes = others.stream().map(Exemption::reason).collect(Collectors.toSet());
        return exemptions.stream()
                .filter(exemption -> !nodes.contains(exemption.reason()))
                .toList();
    }
}
