/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.mitigation.event;

import ac.rook.api.mitigation.RookMitigation;
import ac.rook.api.mitigation.RookMitigationEndReason;
import ac.rook.api.user.event.RookUserEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

import java.util.Optional;

/**
 * Raised after a mitigation ended.
 *
 * <p>Raised once for every mitigation that was not limited to a single packet or setback. If its duration is over, this
 * can be up to one server tick later. Another mitigation of the same type may still be active.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookMitigationEndEvent extends RookUserEvent {

    /**
     * Returns the mitigation.
     *
     * @return the mitigation, equal to the one {@link ac.rook.api.mitigation.RookMitigations#start} returns
     * @since 1.0.0
     */
    RookMitigation mitigation();

    /**
     * Returns why it ended.
     *
     * @return the reason
     * @since 1.0.0
     */
    RookMitigationEndReason reason();

    /**
     * Returns the plugin that ended it with {@link RookMitigation#end(Plugin)}.
     *
     * @return the plugin, empty unless the reason is {@link RookMitigationEndReason#ENDED}
     * @since 1.0.0
     */
    Optional<Plugin> endedBy();
}
