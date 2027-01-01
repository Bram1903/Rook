/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.ground;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.position.ridden.RiddenPosition;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.position.LastStatus;
import ac.rook.core.player.replica.movement.position.Positions;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.player.replica.movement.position.UnsentPush;
import ac.rook.core.player.replica.vehicle.mount.Mount;
import ac.rook.core.player.replica.vehicle.move.SentVehicleMove;
import ac.rook.core.simulation.environment.player.pose.PlayerSize;
import ac.rook.core.simulation.environment.position.PlayerMovement;
import ac.rook.core.simulation.environment.vehicle.VehicleTick;
import ac.rook.core.simulation.result.OnGround;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.state.TriState;
import ac.rook.core.world.change.prediction.Predictions;
import ac.rook.core.world.collision.ground.GroundQuery;
import ac.rook.core.world.collision.step.StepHeights;
import ac.rook.protocol.world.entity.Attribute;

import java.util.Comparator;

public final class OnGroundTracker {

    private final RookPlayer player;
    private final PlayerMovement playerMovement;
    private final EdgeStep edgeStep;
    private final PlayerGround playerGround;
    private final VehicleGround vehicleGround;
    private final VehicleTick vehicleTick;
    private final Location end = new Location();
    private boolean roseIntoAir;

    public OnGroundTracker(RookPlayer player, PlayerMovement playerMovement, PlayerSize size, VehicleTick vehicleTick) {
        GroundQuery query = new GroundQuery(player.world());

        this.player = player;
        this.playerMovement = playerMovement;
        this.edgeStep = new EdgeStep(new StepHeights(player.world(), player.entities()::mayCarry), query);
        this.playerGround = new PlayerGround(player, query, size, edgeStep);
        this.vehicleGround = new VehicleGround(query, player.entities(), new LavaUnderfoot(player.world()), edgeStep);
        this.vehicleTick = vehicleTick;
    }

    public void move() {
        OnGround onGround = player.simulation().onGround();
        SentPosition current = player.positions().current();
        Predictions predictions = player.world().predictions();
        // ClientPacketListener.handleMovePlayer accepts with a PosRot that is never on the ground
        if (player.teleports().acknowledging() != null) {
            onGround.sent(TriState.FALSE, current.y());
            predictions.ghostBlocks().moved(current.y(), false);
            return;
        }
        if (!current.onGround() || !playerMovement.certain()) {
            onGround.clear();
            predictions.ghostBlocks().moved(current.y(), false);
            return;
        }
        TriState ground = playerGround.ground(vehicleTick.leftSeat(), stepHeight());
        onGround.sent(ground, current.y());
        boolean onServerGround = ground.isTrue() && (!predictions.any() || playerGround.onServerGround());
        predictions.ghostBlocks().moved(current.y(), onServerGround);
        if (ground.isFalse()) {
            player.positions().denyGround();
        } else if (predictions.any() && playerGround.predictedOnly()) {
            predictions.ghostBlocks().standOn(playerGround.feet());
        }
    }

    public void applyTo(Tick tick) {
        tick.roseIntoAir(roseIntoAir);
        roseIntoAir = edgeStep.roseIntoAir();
        tick.groundMayChangeUnsent(
                playerMovement.certain() && playerGround.mayChangeUnsent(UnsentPush.sendsBeforeBlockEntities(player)));
    }

    public boolean mayStartOnGround() {
        return playerGround.startGround().canBeTrue();
    }

    private double stepHeight() {
        return player.attributes().value(Attribute.STEP_HEIGHT).max(Comparator.naturalOrder());
    }

    // LivingEntity.maxUpStep, a player in control
    private static double stepHeight(TrackedEntity vehicle) {
        Mount mount = vehicle.mount();
        return mount == null
                ? 0.0
                : Math.max(1.0, mount.attributes().value(Attribute.STEP_HEIGHT).max(Comparator.naturalOrder()));
    }

    public void moveVehicle() {
        OnGround onGround = player.simulation().onGround();
        SentVehicleMove move = player.vehicle().moves().current();
        TrackedEntity vehicle = player.vehicle().moved();
        if (!move.onGround() || vehicle == null || !vehicleTick.travels(vehicle)) {
            onGround.clear();
            return;
        }
        Location start = vehicleTick.startOf(vehicle);
        if (start == null || move.putByServer() || sendsTarget(vehicle)) {
            onGround.sent(TriState.UNKNOWN, move.y());
            return;
        }
        end.position(move.x(), move.y(), move.z());
        boolean startSent = sentFrom(start, player.vehicle().moves().previous(), move.vehicle());
        TriState ground =
                vehicleGround.ground(vehicle, vehicleTick.sizeOf(vehicle), start, startSent, end, stepHeight(vehicle));
        onGround.sent(ground.isFalse() ? vehicleGround.mayRoundFall(vehicle) : ground, move.y());
        if (ground.isFalse()) {
            player.vehicle().moves().denyGround();
        }
    }

    private static boolean sentFrom(Location start, SentVehicleMove last, int vehicle) {
        return last.sent()
                && !last.putByServer()
                && last.vehicle() == vehicle
                && last.x() == start.x()
                && last.z() == start.z();
    }

    // ServerboundMoveVehiclePacket.fromEntity sends the target of an interpolation, with the ground where the vehicle
    // is
    private boolean sendsTarget(TrackedEntity vehicle) {
        RiddenPosition position = vehicle.position().ridden();
        long tick = player.ticks().count();
        return position.driven().mount().mayInterpolate(tick)
                || position.driven().teleportActive(tick)
                || !vehicleTick.drives(vehicle) && position.mayInterpolate(tick);
    }

    // LocalPlayer.sendPosition sends nothing where its status is the one it sent last, which leaves out what it sent as
    // a passenger
    public void quietTick() {
        Positions positions = player.positions();
        LastStatus last = positions.lastStatus();
        if (positions.movesThisTick() > 0 || !playerMovement.certain()) {
            return;
        }
        if (!last.known()) {
            // who may have sent the last one as a passenger, and would have sent the ground it got if it did not
            if (last.onGround() && playerGround.unsentGround().canBeTrue()) {
                positions.standOnGround();
            }
            return;
        }
        if (!last.onGround() || playerGround.unsentGround().canBeTrue()) {
            positions.useLastStatus();
        } else {
            positions.denyGround();
        }
    }
}
