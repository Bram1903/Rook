/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation;

import ac.rook.core.PlaySession;
import ac.rook.core.entity.interpolation.handler.InterpolationHandler;
import ac.rook.core.entity.interpolation.handler.InterpolationHandlers;
import ac.rook.core.entity.update.EntityUpdates;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.entity.update.UpdateTicks;
import ac.rook.core.player.client.tick.rate.TickRate;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

record Simulated(Release release, EntityType type, boolean alongTrack) {

    private static final TickRate REGULAR =
            new PlaySession(Release.V26_4).player().ticks().rate();

    static final List<Simulated> KINDS = List.of(
            new Simulated(Release.V1_21_4, EntityType.ZOMBIE, false),
            new Simulated(Release.V1_21_4, EntityType.MINECART, false),
            new Simulated(Release.V1_21_8, EntityType.ZOMBIE, false),
            new Simulated(Release.V1_21_11, EntityType.PLAYER, false),
            new Simulated(Release.V1_21_11, EntityType.ARROW, false),
            new Simulated(Release.V1_21_11, EntityType.MINECART, false),
            new Simulated(Release.V1_21_11, EntityType.ENDER_DRAGON, false),
            new Simulated(Release.V26_3, EntityType.ZOMBIE, false),
            new Simulated(Release.V26_3, EntityType.PLAYER, false),
            new Simulated(Release.V26_4, EntityType.ZOMBIE, false),
            new Simulated(Release.V26_4, EntityType.PLAYER, false),
            new Simulated(Release.V26_4, EntityType.OAK_BOAT, false),
            new Simulated(Release.V26_4, EntityType.MINECART, false),
            new Simulated(Release.V26_4, EntityType.ENDER_DRAGON, false),
            new Simulated(Release.V1_21_4, EntityType.MINECART, true),
            new Simulated(Release.V26_4, EntityType.MINECART, true));

    InterpolationHandlers handlers() {
        TriState experiments = TriState.of(alongTrack);
        return new InterpolationHandlers(release.protocol(), HeadlessProtocol.data(release), _ -> experiments);
    }

    int maxHandlers() {
        return release.equals(Release.V26_3) ? 8 : 16;
    }

    EntityInterpolation rook(Exchange exchange, EntityUpdates updates) {
        return rook(start(exchange), updates, exchange.ticks());
    }

    EntityInterpolation rook(PossiblePosition start, EntityUpdates updates, UpdateTicks ticks) {
        InterpolationHandlers handlers = handlers();
        return new EntityInterpolation(
                handlers.create(type, start),
                (position, target) -> handlers.create(type, position, target),
                updates,
                ticks,
                REGULAR,
                maxHandlers(),
                0);
    }

    List<@Nullable Box> client(Exchange exchange) {
        InterpolationHandler handler = handlers().create(type, start(exchange));
        List<@Nullable Box> positions = new ArrayList<>();
        positions.add(start(exchange).toBox());
        int next = 0;
        for (long tick = 1; tick <= exchange.counts; tick++) {
            while (next < exchange.updates.size() && exchange.updates.get(next).handledBefore() <= tick) {
                if (!handler.interpolateTo(exchange.updates.get(next++).update())) {
                    return positions;
                }
            }
            positions.add(handler.position().toBox());
            handler.interpolate();
        }
        return positions;
    }

    static PossiblePosition start(Exchange exchange) {
        return new PossiblePosition(exchange.startX, 64.0, exchange.startZ);
    }

    static boolean contains(Box box, Box point) {
        return box.minX() <= point.minX()
                && point.maxX() <= box.maxX()
                && box.minY() <= point.minY()
                && point.maxY() <= box.maxY()
                && box.minZ() <= point.minZ()
                && point.maxZ() <= box.maxZ();
    }
}
