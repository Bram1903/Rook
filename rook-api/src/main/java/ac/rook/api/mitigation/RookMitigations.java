/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.mitigation;

import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;
import java.util.Optional;

/**
 * The mitigations of a player.
 *
 * <p>Safe from any thread.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookMitigations {

    /**
     * Lists the active mitigations of checks and plugins.
     *
     * @return an immutable snapshot
     * @since 1.0.0
     */
    List<RookMitigation> active();

    /**
     * Starts a mitigation.
     *
     * <p>Raises a {@link ac.rook.api.mitigation.event.RookPluginMitigationEvent} before it returns, which other plugins
     * may cancel. The mitigation starts on the player's connection thread, before their next packet. It ends when its
     * duration is over, {@link RookMitigation#end(Plugin)} is called, its plugin is disabled or the player leaves. If
     * two mitigations have the same type, the stronger one applies.
     *
     * @param plugin the plugin that starts it
     * @param request the mitigation to start
     * @return the mitigation, empty if another plugin cancelled it or the player left
     * @throws IllegalStateException if the plugin is not enabled
     * @since 1.0.0
     */
    Optional<RookMitigation> start(Plugin plugin, RookMitigationRequest request);
}
