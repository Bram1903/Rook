/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.collision.vehicle;

import ac.rook.core.math.Area;
import ac.rook.core.math.MutableBox;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.vehicle.TickBoat;
import ac.rook.core.simulation.tick.vehicle.TickVehicle;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.collision.BlockCollisionQuery;
import ac.rook.core.world.collision.fluid.BoatWater;
import ac.rook.core.world.query.BlockArea;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

final class BoatSurroundings {

    private static final Release KEEPS_LAST_MOVE = Release.V1_21_5; // Entity.move, checkFallDamage
    private static final double MAX_FALL = 4.0;

    private final BlockCollisionQuery collisionQuery;
    private final BoatWater water;
    private final boolean keepsLastMove;
    private final MutableBox middle = MutableBox.empty();
    private final MutableBox way = MutableBox.empty();
    private final Span level = new Span();

    BoatSurroundings(BlockCollisionQuery collisionQuery, PacketWorld world, Protocol protocol) {
        this.collisionQuery = collisionQuery;
        this.water = new BoatWater(world);
        this.keepsLastMove = protocol.isAtLeast(KEEPS_LAST_MOVE);
    }

    // AbstractBoat.getStatus, where the boat was before its move
    void collect(Tick tick, MutableBox boat) {
        TickVehicle vehicle = tick.vehicle();
        TickBoat into = vehicle.boat();
        double lastMovedY =
                keepsLastMove ? tick.previous().y() - tick.beforePrevious().y() : 0.0;
        TriState wasInAir = into.inWater().or(into.onLand()).not();
        water.findLevel(boat, into.waterLevel());
        water.findLevelAbove(boat, lastMovedY, into.waterLevelAbove());
        if (vehicle.mounting() && vehicle.interpolation().sentTicks() > 1) {
            includeLevelOnWay(tick, boat, lastMovedY, into.waterLevelAbove());
        }
        into.wasInAir(wasInAir)
                .underWater(water.isUnder(boat))
                .underFlowingWater(water.flowsAbove())
                .inWater(BoatWater.isBelow(boat.minY(), into.waterLevel()).or(into.underWater()))
                .onLand(collisionQuery.boatGround(boat, into.landFriction()));
        if (vehicle.teleporting() || vehicle.mounting()) {
            into.clearStatus();
            boolean first = vehicle.mount().ticks() == 1;
            if (staysInWater(boat, vehicle.interpolation().movement(), first ? MAX_FALL : 0.0)) {
                into.inWater(TriState.TRUE).wasInAir(first ? TriState.FALSE : wasInAir);
            }
        }
    }

    // ServerboundMoveVehiclePacket.fromEntity leaves out the first of the two ticks, and the boat may land in the
    // second
    private void includeLevelOnWay(Tick tick, MutableBox boat, double lastMovedY, Span into) {
        double movedX = tick.current().x() - tick.previous().x();
        double movedZ = tick.current().z() - tick.previous().z();
        way.set(
                boat.minX() + Math.min(movedX, 0.0),
                boat.minY(),
                boat.minZ() + Math.min(movedZ, 0.0),
                boat.maxX() + Math.max(movedX, 0.0),
                boat.maxY(),
                boat.maxZ() + Math.max(movedZ, 0.0));
        if (BlockArea.tooLarge(way)) {
            return; // no interpolation goes that far
        }
        water.findLevelAbove(way, lastMovedY, level);
        into.include(level);
    }

    // on its way to where the server put it, the boat covers the middle of its box at each height,
    // of which one in the air is enough for a lift
    private boolean staysInWater(MutableBox boat, Area way, double fallen) {
        middle.set(
                boat.minX() + way.x().max(),
                boat.minY() + way.y().min(),
                boat.minZ() + way.z().max(),
                boat.maxX() + way.x().min(),
                boat.maxY() + way.y().min(),
                boat.maxZ() + way.z().min());
        boolean covers = middle.minX() < middle.maxX() && middle.minZ() < middle.maxZ();
        return covers && water.coversUpTo(boat.minY() + way.y().max() + fallen, middle, level);
    }
}
