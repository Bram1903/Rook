/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.mitigation.MitigationActions;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.connection.limit.action.HitLimit;
import ac.rook.core.player.connection.limit.action.PendingSlotLimit;
import ac.rook.core.player.connection.limit.action.PlacementLimit;
import ac.rook.core.player.connection.limit.movement.BlinkLimit;
import ac.rook.core.player.connection.limit.movement.KnownMovement;
import ac.rook.core.player.connection.limit.movement.PendingChangeLimit;
import ac.rook.core.player.connection.limit.movement.StaleViewLimit;
import ac.rook.core.player.connection.limit.response.PausedConnection;
import ac.rook.core.player.connection.limit.response.ResponseOrder;
import ac.rook.core.player.connection.limit.response.ResponseTimeout;
import lombok.Getter;

import java.util.concurrent.TimeUnit;

public final class ConnectionLimits {

    private final RookPlayer player;
    private final ConfigHolder config;

    @Getter
    private final ResponseOrder responseOrder;

    @Getter
    private final ResponseTimeout responseTimeout;

    @Getter
    private final PausedConnection pausedConnection;

    private final PendingChangeLimit pendingChange;

    @Getter
    private final StaleViewLimit staleView;

    @Getter
    private final BlinkLimit blink;

    @Getter
    private final KnownMovement knownMovement;

    @Getter
    private final HitLimit hits;

    @Getter
    private final PlacementLimit placements;

    @Getter
    private final PendingSlotLimit slots;

    public ConnectionLimits(RookPlayer player, ConfigHolder config, MitigationActions actions) {
        this.player = player;
        this.config = config;
        this.responseOrder = new ResponseOrder(player, config);
        this.responseTimeout = new ResponseTimeout(player, config);
        this.pausedConnection = new PausedConnection(player, config);
        this.pendingChange = new PendingChangeLimit(player);
        this.staleView = new StaleViewLimit(player, pendingChange);
        this.blink = new BlinkLimit(player, config);
        this.knownMovement = new KnownMovement(player, actions);
        this.hits = new HitLimit(player);
        this.placements = new PlacementLimit(player);
        this.slots = new PendingSlotLimit(player);
    }

    public void tickEnd(long nanos) {
        pausedConnection.responded(nanos);
        staleView.setBack(nanos);
        pendingChange.tickEnd(nanos);
        blink.tickEnd();
    }

    public void tickSimulated(long nanos) {
        blink.setBack(nanos);
        pendingChange.tickSimulated(nanos);
    }

    public boolean enabled() {
        return config().mitigate() && player.recording().mitigates();
    }

    public long compensation() {
        return player.latency().compensation(TimeUnit.MILLISECONDS.toNanos(config().maxPingMillis()));
    }

    // how far past its reach a hit may be on the server
    public double maxExtraReach() {
        return config().maxExtraReach();
    }

    private ConnectionConfig config() {
        return config.current().connection();
    }
}
