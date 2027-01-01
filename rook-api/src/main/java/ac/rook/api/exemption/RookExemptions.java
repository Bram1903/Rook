/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.exemption;

import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;
import java.util.Optional;

/**
 * The exemptions of a player.
 *
 * <p>Safe from any thread.
 *
 * {@snippet :
 * user.exemptions().start(plugin, RookExemptionRequest.of(RookExemptionScope.category(RookCheckCategory.MOVEMENT))
 *         .lasting(Duration.ofSeconds(5))
 *         .reason("Launch pad"));
 * }
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookExemptions {

    /**
     * Lists the active exemptions of every plugin.
     *
     * @return an immutable snapshot
     * @since 1.0.0
     */
    List<RookExemption> active();

    /**
     * Exempts the player.
     *
     * <p>Raises a {@link ac.rook.api.exemption.event.RookExemptionStartEvent} before it returns, which other plugins
     * may cancel. The exemption starts on the player's connection thread, before their next packet. Active mitigations
     * it covers end.
     *
     * @param plugin the plugin that exempts the player
     * @param request the exemption to start
     * @return the exemption, empty if another plugin cancelled it or the player left
     * @throws IllegalStateException if the plugin is not enabled
     * @since 1.0.0
     */
    Optional<RookExemption> start(Plugin plugin, RookExemptionRequest request);
}
