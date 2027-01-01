/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.tracker;

import ac.rook.core.entity.interpolation.EntityInterpolation;
import ac.rook.core.entity.interpolation.InterpolatedTypes;
import ac.rook.core.entity.interpolation.flight.FlightPath;
import ac.rook.core.entity.interpolation.handler.InterpolationHandlers;
import ac.rook.core.entity.position.EntitySurroundings;
import ac.rook.core.entity.riding.RidingRules;
import ac.rook.core.entity.update.UpdateTicks;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.user.ProtocolUser;
import lombok.Getter;

@Getter
public final class PlayerContext {

    private final InterpolationHandlers handlers;
    private final InterpolatedTypes interpolatedTypes;
    private final RidingRules ridingRules;
    private final int maxHandlers;
    private final UpdateTicks updateTicks;
    private final ClientTicks ticks;
    private final Transactions transactions;
    private final ProtocolUser user;
    private final EntitySurroundings surroundings;
    private final FlightPath flightPath;

    public PlayerContext(RookPlayer player) {
        Protocol protocol = player.user().protocol();
        GameData data = player.user().data();

        this.handlers = new InterpolationHandlers(protocol, data, player.level()::isFeatureEnabled);
        this.interpolatedTypes = new InterpolatedTypes(protocol, data, player.level()::isFeatureEnabled);
        this.ridingRules = new RidingRules(protocol, data);
        this.maxHandlers = EntityInterpolation.maxHandlers(protocol);
        this.updateTicks = new UpdateTicks(player.transactions());
        this.ticks = player.ticks();
        this.transactions = player.transactions();
        this.user = player.user();
        this.surroundings = new EntitySurroundings(player.world());
        this.flightPath = new FlightPath(player);
    }

    // another one once the server sends its tags again
    public GameData data() {
        return user.data();
    }

    public int ping() {
        return (int) transactions.lastTransactionSent();
    }

    public int tick() {
        return (int) (ticks.count() + 1);
    }
}
