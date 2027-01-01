/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.integration;

import ac.rook.api.user.RookUser;
import ac.rook.api.user.RookUsers;
import ac.rook.core.BuildInfo;
import ac.rook.plugin.api.placeholder.PaperRookPlaceholders;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

final class RookExpansion extends PlaceholderExpansion {

    private final Plugin plugin;
    private final RookUsers users;
    private final PaperRookPlaceholders placeholders;

    RookExpansion(Plugin plugin, RookUsers users, PaperRookPlaceholders placeholders) {
        this.plugin = plugin;
        this.users = users;
        this.placeholders = placeholders;
    }

    @Override
    public String getIdentifier() {
        return "rook";
    }

    @Override
    public String getAuthor() {
        return String.join(", ", plugin.getPluginMeta().getAuthors());
    }

    @Override
    public String getVersion() {
        return BuildInfo.VERSION;
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(@Nullable OfflinePlayer player, String name) {
        Optional<RookUser> user = player == null ? Optional.empty() : users.byUuid(player.getUniqueId());
        return user.map(found -> placeholders.value(found, name))
                .orElseGet(() -> placeholders.valueWithoutPlayer(name))
                .orElse(null);
    }
}
