/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.mitigation.event;

import ac.rook.api.mitigation.RookMitigationRequest;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised before a mitigation of a plugin starts. That plugin receives the event too.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookPluginMitigationEvent extends RookMitigationEvent {

    /**
     * Returns the plugin that starts the mitigation.
     *
     * @return the plugin
     * @since 1.0.0
     */
    Plugin plugin();

    /**
     * Returns the request of the plugin.
     *
     * @return the request
     * @since 1.0.0
     */
    RookMitigationRequest request();
}
