/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client;

import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.entity.event.EntityEvent;
import ac.rook.protocol.user.ProtocolUser;
import lombok.Getter;

import java.util.Set;

// an operator's screen stays open when the permission goes, so what counts is whether the player ever had it
public final class OperatorHistory {

    private static final Set<EntityEvent.Type> GAMEMASTER = Set.of(
            EntityEvent.Type.PERMISSION_LEVEL_GAMEMASTERS,
            EntityEvent.Type.PERMISSION_LEVEL_ADMINS,
            EntityEvent.Type.PERMISSION_LEVEL_OWNERS);

    private final ProtocolUser user;

    @Getter
    private boolean everGamemaster;

    public OperatorHistory(ProtocolUser user) {
        this.user = user;
    }

    public void entityEvent(EntityEvent packet, AfterContext context) {
        if (!context.cancelled() && packet.entityId() == user.entityId()) {
            EntityEvent.Type event = packet.event();
            everGamemaster |= event != null && GAMEMASTER.contains(event);
        }
    }
}
