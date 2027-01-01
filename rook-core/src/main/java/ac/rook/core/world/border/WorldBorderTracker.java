/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.border;

import ac.rook.core.player.client.tick.rate.TickRate;
import ac.rook.core.player.replica.level.LevelListener;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.world.border.InitializeBorder;
import ac.rook.protocol.packet.play.clientbound.world.border.SetBorderCenter;
import ac.rook.protocol.packet.play.clientbound.world.border.SetBorderLerpSize;
import ac.rook.protocol.packet.play.clientbound.world.border.SetBorderSize;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

public final class WorldBorderTracker implements LevelListener {

    private static final Release LERPS_IN_TICKS = Release.V1_21_11; // WorldBorder.lerpSizeBetween
    private static final long NANOS_PER_MILLI = 1_000_000L;

    private final WorldBorder border;
    private final long lerpUnit;

    public WorldBorderTracker(WorldBorder border, Protocol protocol) {
        this.border = border;
        this.lerpUnit = protocol.isAtLeast(LERPS_IN_TICKS) ? TickRate.DEFAULT_INTERVAL : NANOS_PER_MILLI;
    }

    public void initializeBorder(InitializeBorder packet, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        BorderExtent centered = border.newest()
                .absoluteMaxSize(packet.newAbsoluteMaxSize())
                .center(packet.newCenterX(), packet.newCenterZ());
        border.set(centered.size(size(packet.oldSize(), packet.newSize(), packet.lerpTime(), context)));
    }

    public void setBorderCenter(SetBorderCenter packet, AfterContext context) {
        if (!context.cancelled()) {
            border.set(border.newest().center(packet.newCenterX(), packet.newCenterZ()));
        }
    }

    public void setBorderSize(SetBorderSize packet, AfterContext context) {
        if (!context.cancelled()) {
            border.set(border.newest().size(new BorderSize(packet.size())));
        }
    }

    public void setBorderLerpSize(SetBorderLerpSize packet, AfterContext context) {
        if (!context.cancelled()) {
            border.set(border.newest().size(size(packet.oldSize(), packet.newSize(), packet.lerpTime(), context)));
        }
    }

    private BorderSize size(double from, double to, long lerpTime, AfterContext context) {
        return new BorderSize(from, to, (long) ((double) lerpTime * lerpUnit), context.nanos());
    }

    @Override
    public void newLevel() {
        border.set(BorderExtent.DEFAULT);
    }
}
