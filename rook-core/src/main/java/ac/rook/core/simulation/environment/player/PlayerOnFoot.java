/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.player;

import ac.rook.core.math.MutableBox;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.environment.collision.EntityColliders;
import ac.rook.core.simulation.environment.collision.player.PlacedFluid;
import ac.rook.core.simulation.environment.collision.player.PlayerSurroundings;
import ac.rook.core.simulation.environment.player.flight.AutoSpinAttack;
import ac.rook.core.simulation.environment.player.flight.GlideOnClimbable;
import ac.rook.core.simulation.environment.player.flight.Rain;
import ac.rook.core.simulation.environment.player.pose.PlayerPose;
import ac.rook.core.simulation.environment.player.pose.PlayerSize;
import ac.rook.core.simulation.environment.player.sprint.MinorCollision;
import ac.rook.core.simulation.environment.player.sprint.UnderWater;
import ac.rook.core.simulation.environment.player.sprint.WallSprint;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.state.TriState;
import ac.rook.core.world.change.prediction.Predictions;
import ac.rook.core.world.collision.BlockCollisionQuery;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import org.jspecify.annotations.Nullable;

public final class PlayerOnFoot {

    private final RookPlayer player;
    private final BlockCollisionQuery collisionQuery;
    private final PlayerSize size;
    private final PlayerPose pose;
    private final PlayerSurroundings surroundings;
    private final AutoSpinAttack autoSpinAttack;
    private final GlideOnClimbable glideOnClimbable;
    private final UnderWater underWater;
    private final MinorCollision minorCollision = new MinorCollision();
    private final WallSprint wallSprint;
    private final PlacedFluid placedFluid;
    private final MutableBox start = MutableBox.empty();
    private final Location sentAt = new Location();
    private @Nullable Pose certainPose;
    private boolean mayHaveRidden; // in the last tick, which UnderWater takes the pose from

    public PlayerOnFoot(
            RookPlayer player,
            BlockCollisionQuery collisionQuery,
            EntityColliders colliders,
            PlayerSize size,
            PlayerPose pose) {
        Protocol protocol = player.user().protocol();

        this.player = player;
        this.collisionQuery = collisionQuery;
        this.size = size;
        this.pose = pose;
        this.surroundings =
                new PlayerSurroundings(collisionQuery, player.entities(), player.vehicle(), colliders, size, pose);
        this.autoSpinAttack = new AutoSpinAttack(
                player.spinAttack(), new Rain(player.weather(), player.level(), player.world()), player.ticks());
        this.glideOnClimbable = new GlideOnClimbable(protocol);
        this.underWater = new UnderWater(size, player.flags().swimming(), protocol);
        this.wallSprint = new WallSprint(player.attributes().sprintModifier());
        this.placedFluid = new PlacedFluid(player.world());
    }

    // Player.updatePlayerPose, whether the last one left the eye as low as a swim, a glide, a spin and a crawl do
    public boolean mayBeFlat() {
        SentPosition last = player.positions().previous();
        boolean mayCrawl = last.atAcceptedPosition() && !surroundings.fitsEveryPose() || surroundings.mayCrawl(last);
        return !mayHaveRidden && mayCrawl || underWater.mayBeFlat() || pose.mayBeFlat() || autoSpinAttack.mayBeFlat();
    }

    public @Nullable Pose certainPose() {
        return certainPose;
    }

    public boolean mayBeCrouching() {
        return pose.mayBeCrouching()
                || surroundings.mayNotStand(player.positions().previous());
    }

    public void applySpin(Tick tick) {
        autoSpinAttack.applySpin(tick);
    }

    public void findSurroundings(Tick tick, TriState dead) {
        surroundings.applyTo(tick);
        tick.collision().playerDead(dead);
        if (player.teams().neverPushed().isTrue()) {
            tick.entityPush().clear();
        } else if (!tick.entityPush().isZero() && mayNotBePushed(tick, dead)) {
            tick.entityPush().mayNotPush();
        } else if (!player.simulation().config().preventNoPush()) {
            tick.entityPush().mayBeIgnored();
        }
        glideOnClimbable.applyTo(tick);
        autoSpinAttack.applyLaunch(tick, size.maxHeight());
    }

    // EntitySelector.pushableBy, LivingEntity.isPushable, Entity.push and ClientLevel.tickEntities
    private boolean mayNotBePushed(Tick tick, TriState dead) {
        int x = BlockPosition.floor(tick.current().x());
        int z = BlockPosition.floor(tick.current().z());
        return player.teams()
                        .neverPushed()
                        .or(dead)
                        .or(tick.pose().sleeping())
                        .or(tick.spectator())
                        .or(tick.vehicle().passenger())
                        .or(tick.collision().climbable().after())
                        .or(player.carriesEntity().is(true))
                        .or(player.world()
                                .hasChunksAt(x - 2, z - 2, x + 2, z + 2)
                                .not())
                        .canBeTrue()
                || !tick.entitiesTicked()
                || !tick.positionSent() && tick.teleports().positionPending();
    }

    public boolean putBack(Tick tick, TriState dead) {
        Predictions predictions = player.world().predictions();
        if (!predictions.startPutBack()) {
            return false;
        }
        findSurroundings(tick, dead);
        predictions.removeEnding();
        return !tick.collision().putBack().isZero();
    }

    // a client that may be off its vehicle already sends where it is, while the tick has it on the seat
    private boolean mayHaveSentInFluid(Tick tick) {
        if (!tick.positionSent() || !tick.vehicle().passenger().isUnknown()) {
            return false;
        }
        SentPosition sent = player.positions().current();
        return collisionQuery.mayTouchFluid(size.largestBox(sentAt.position(sent.x(), sent.y(), sent.z()), start));
    }

    public void applySprint(Tick tick) {
        underWater.applyTo(tick, mayHaveSentInFluid(tick));
        minorCollision.applyTo(tick);
        wallSprint.applyTo(tick);
    }

    private @Nullable Pose poseAfter(Tick tick, SimulationResult result) {
        if (tick.mover().vehicle() || tick.teleports().teleported() || !surroundings.fitsEveryPose()) {
            return null;
        }
        if (result.everyFit(branch -> branch.fallFlying() || branch.swimming())) {
            return Pose.SWIMMING;
        }
        boolean maySpin =
                tick.spin().spinning() || tick.spin().wasAutoSpinAttack().canBeTrue();
        return !maySpin && result.everyFit(PlayerOnFoot::crouches) ? Pose.CROUCHING : null;
    }

    private static boolean crouches(Branch branch) {
        return branch.keys().shift() && !branch.flying() && !branch.fallFlying() && !branch.swimming();
    }

    public void simulated(Tick tick, SimulationResult result) {
        surroundings.tickSimulated(tick);
        mayHaveRidden = UnderWater.rides(tick) || tick.vehicle().passenger().canBeTrue();
        certainPose = poseAfter(tick, result);
        if (certainPose == Pose.SWIMMING) {
            pose.nextTallest(Pose.SWIMMING);
        }
        if (!tick.mover().vehicle()) {
            minorCollision.tickSimulated(result);
            placedFluid.tickSimulated(size.largestBox(tick.previous(), start), result);
        }
    }
}
