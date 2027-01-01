/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.exemption.event;

import ac.rook.api.exemption.RookExemption;
import ac.rook.api.exemption.RookExemptionEndReason;
import ac.rook.api.user.event.RookUserEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

import java.util.Optional;

/**
 * Raised after an exemption ended.
 *
 * <p>Raised once for every exemption that started. If its duration is over, this can be up to one server tick later.
 * Another exemption may still cover the same checks.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookExemptionEndEvent extends RookUserEvent {

    /**
     * Returns the exemption.
     *
     * @return the exemption, equal to the one in the {@link RookExemptionStartEvent}
     * @since 1.0.0
     */
    RookExemption exemption();

    /**
     * Returns why it ended.
     *
     * @return the reason
     * @since 1.0.0
     */
    RookExemptionEndReason reason();

    /**
     * Returns the plugin that ended it with {@link RookExemption#end(Plugin)}.
     *
     * @return the plugin, empty unless the reason is {@link RookExemptionEndReason#ENDED}
     * @since 1.0.0
     */
    Optional<Plugin> endedBy();
}
