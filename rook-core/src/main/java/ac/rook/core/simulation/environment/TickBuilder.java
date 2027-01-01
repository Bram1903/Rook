/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment;

import ac.rook.core.check.impl.movement.Simulation;
import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.exemption.Exempt;
import ac.rook.core.exemption.Exemptions;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.simulation.environment.collision.EntityColliders;
import ac.rook.core.simulation.environment.collision.vehicle.VehicleSurroundings;
import ac.rook.core.simulation.environment.ground.OnGroundTracker;
import ac.rook.core.simulation.environment.ground.StandingGround;
import ac.rook.core.simulation.environment.ground.UnreachedGround;
import ac.rook.core.simulation.environment.ground.UnseenGround;
import ac.rook.core.simulation.environment.knockback.PlayerKnockbacks;
import ac.rook.core.simulation.environment.knockback.RavagerRoars;
import ac.rook.core.simulation.environment.player.PlayerDeath;
import ac.rook.core.simulation.environment.player.PlayerOnFoot;
import ac.rook.core.simulation.environment.player.PlayerSleep;
import ac.rook.core.simulation.environment.player.PlayerTick;
import ac.rook.core.simulation.environment.player.input.ImmobileInput;
import ac.rook.core.simulation.environment.player.input.UnsentSlot;
import ac.rook.core.simulation.environment.player.pose.PlayerPose;
import ac.rook.core.simulation.environment.player.pose.PlayerSize;
import ac.rook.core.simulation.environment.position.InsidePlacement;
import ac.rook.core.simulation.environment.position.PlayerMovement;
import ac.rook.core.simulation.environment.position.PlayerPositions;
import ac.rook.core.simulation.environment.position.PlayerTeleport;
import ac.rook.core.simulation.environment.vehicle.VehicleTick;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.player.PossibleInputs;
import ac.rook.core.simulation.tick.position.ClientPlacements;
import ac.rook.core.simulation.vehicle.Mover;
import ac.rook.core.state.TriState;
import ac.rook.core.world.change.prediction.GhostBlocks;
import ac.rook.core.world.collision.BlockCollisionQuery;
import ac.rook.core.world.collision.ServerSurroundings;
import ac.rook.core.world.collision.ground.StandingQuery;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.player.SetCamera;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.player.input.Input;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class TickBuilder {

    private static final int EVERY_TYPE = (1 << Simulation.TYPES.size()) - 1;

    private static final Release SENDS_AFTER_BLOCK_ENTITIES = Release.V26_3; // Minecraft.tick, sendChanges

    private final RookPlayer player;
    private final Tick tick = new Tick();
    private final PlayerSize size;
    private final PlayerPositions playerPositions;
    private final PlayerMovement playerMovement;
    private final InsidePlacement insidePlacement;
    private final UnsentSlot unsentSlot;
    private final PlayerTeleport playerTeleport;
    private final PlayerTick playerTick;
    private final PlayerPose playerPose;
    private final PlayerDeath playerDeath;
    private final PlayerSleep playerSleep;
    private final ImmobileInput immobileInput = new ImmobileInput();
    private final PlayerOnFoot onFoot;
    private final PlayerKnockbacks playerKnockbacks;
    private final RavagerRoars ravagerRoars;
    private final MutableBox pushed = MutableBox.empty();
    private final VehicleTick vehicleTick;
    private final VehicleSurroundings vehicleSurroundings;
    private final OnGroundTracker onGroundTracker;
    private final UnseenGround unseenGround;
    private final UnreachedGround unreachedGround;
    private final PossibleInputs previousKeys = new PossibleInputs();

    public TickBuilder(RookPlayer player) {
        GameData data = player.user().data();
        Protocol protocol = player.user().protocol();
        BlockCollisionQuery collisionQuery = new BlockCollisionQuery(player.world(), protocol);
        EntityColliders colliders = new EntityColliders(player.entities(), player.entities()::mayCollide);
        StandingQuery standingQuery = new StandingQuery(player.world());

        this.player = player;
        this.size = new PlayerSize(data);
        this.playerPositions = new PlayerPositions(player.positions());
        this.playerMovement = new PlayerMovement(player);
        this.insidePlacement = new InsidePlacement(
                player.world().predictions(), player.attributes().appliedScale());
        this.unsentSlot = new UnsentSlot(
                player.inventory().usingItem(), player.inventory().selectedSlot());
        this.playerTeleport = new PlayerTeleport(player.positions(), player.teleports());
        this.playerTick = new PlayerTick(player);
        this.playerPose = new PlayerPose(player.flags().pose(), player.vehicle());
        this.playerDeath = new PlayerDeath(player.health(), player.clientLoad());
        this.playerSleep = new PlayerSleep(player.flags(), protocol);
        this.onFoot = new PlayerOnFoot(player, collisionQuery, colliders, size, playerPose);
        this.playerKnockbacks = new PlayerKnockbacks(player.velocities());
        this.ravagerRoars = new RavagerRoars(player.stunnedRavagers(), player.ticks());
        this.vehicleTick = new VehicleTick(player, collisionQuery, size);
        this.vehicleSurroundings =
                new VehicleSurroundings(collisionQuery, player.world(), player.entities(), player.ticks(), protocol);
        this.onGroundTracker = new OnGroundTracker(player, playerMovement, size, vehicleTick);
        this.unseenGround = new UnseenGround(collisionQuery, size);
        this.unreachedGround = new UnreachedGround(
                onGroundTracker, player.simulation().setback().current());

        tick.fluid().waterDrag(drag(data, BlockType.WATER)).lavaDrag(drag(data, BlockType.LAVA));
        tick.pushSentInTick(protocol.isAtLeast(SENDS_AFTER_BLOCK_ENTITIES));
        player.simulation()
                .setback()
                .standOn(new StandingGround(
                        standingQuery,
                        colliders,
                        new ServerSurroundings(player.world(), protocol),
                        player.world().border(),
                        size));
    }

    private static float drag(GameData data, BlockType fluid) {
        return Objects.requireNonNull(data.blockStates().defaultState(fluid))
                .fluidState()
                .drag();
    }

    public void newPlayer(AfterContext context, boolean keepsMotion) {
        playerMovement.newPlayer(context, keepsMotion);
        if (!context.cancelled()) {
            player.transactions().queueToPrePing(this::mayBeNewPlayer);
            player.queueToPostPing(this::newPlayer);
        }
    }

    private void mayBeNewPlayer() {
        playerDeath.mayBeNewPlayer();
        previousKeys.add(Input.EMPTY);
    }

    private void newPlayer() {
        playerDeath.newPlayer();
        previousKeys.add(Input.EMPTY); // it may have ticked with keys of its own by now
    }

    public void setCamera(SetCamera packet, AfterContext context) {
        playerMovement.setCamera(packet, context);
    }

    public boolean movedUnseen() {
        return playerMovement.movedUnseen();
    }

    // LivingEntity.tick levels the pitch of one asleep, and stopSleeping rotates it to the bed, level too
    public boolean mayBeAsleep() {
        TriState slept = player.simulation().result().tick().pose().sleeping();
        return player.flags().sleeping().is(true).or(slept).canBeTrue();
    }

    public boolean mayBeOtherCamera() {
        return playerMovement.mayBeOtherCamera();
    }

    public boolean mayPickUnticked(long tick) {
        return playerMovement.mayPickUnticked(tick);
    }

    public boolean mayBeFlat() {
        return onFoot.mayBeFlat();
    }

    public @Nullable Pose certainPose() {
        return onFoot.certainPose();
    }

    public boolean mayBeCrouching() {
        return previousKeys.mayHoldShift() || onFoot.mayBeCrouching();
    }

    public void move() {
        onGroundTracker.move();
    }

    public void moveVehicle() {
        onGroundTracker.moveVehicle();
    }

    public void tickEnd() {
        player.transactions().reads().start();
        player.vehicle().mayBeFlat(!player.vehicle().riding().isFalse() && mayRideFlat());
        onGroundTracker.quietTick();
        onGroundTracker.applyTo(tick);
        TriState dead = applyPlayer();
        applyExemptions(tick);
        tick.flightUnchecked(!player.simulation().config().simulateFlying() && tick.fliesAllowed());
        TrackedEntity driven = vehicleTick.applyTo(tick);
        vehicleTick.riderTicked(previousKeys, tick.otherCamera());
        insidePlacement.applyTo(tick);
        if (driven != null) {
            tick.spin().launch(TriState.FALSE);
            vehicleSurroundings.applyTo(tick, driven, vehicleTick.sizeOf(driven));
            vehicleTick.applySurroundings(tick, driven);
        } else {
            TrackedEntity uncontrolled = vehicleTick.uncontrolledMount(tick);
            vehicleSurroundings.stopDriving(tick);
            if (uncontrolled != null) {
                vehicleSurroundings.applyUncontrolled(tick, uncontrolled, vehicleTick.sizeOf(uncontrolled));
                vehicleTick.applyUncontrolled(tick);
            }
            onFoot.findSurroundings(tick, dead);
        }
        updateRoars(driven);
        onFoot.applySprint(tick);
        applyPlacements(tick.placements());
        unsentSlot.applyTo(tick);
        SimulationResult result = player.simulation().tick(tick, () -> driven == null && onFoot.putBack(tick, dead));
        unsentSlot.simulated(result);
        unreachedGround.simulated(tick, result);
        vehicleTick.simulated(result);
        onFoot.simulated(tick, result);
        if (tick.enteredBlock()) {
            player.positions().denyPosition(tick.previous());
        }
    }

    // what the player sent and what the server wrote of it, whatever is around it. Whether it is dead
    private TriState applyPlayer() {
        playerPositions.applyTo(tick);
        playerTeleport.applyTo(tick);
        playerMovement.applyTo(tick);
        if (tick.groundMayChangeUnsent()) {
            tick.previous().onGround(true);
        }
        unseenGround.applyTo(tick, tick.movedUnseen() && onGroundTracker.mayStartOnGround());
        unreachedGround.applyTo(tick);
        tick.previousKeys().set(previousKeys);
        playerTick.applyTo(tick);
        playerPose.applyTo(tick);
        TriState dead = playerDeath.applyTo(tick);
        playerPositions.applyUnsent(tick);
        TriState asleep = playerSleep.applyTo(tick);
        TriState immobile = dead.or(asleep);
        tick.sprint().forwardWhileImmobile(immobile.canBeTrue() && tick.keys().mayHoldForward());
        immobileInput.applyTo(tick.keys(), immobile);
        updatePreviousKeys();
        boolean lies = asleep.isTrue() && !playerSleep.mayGlide();
        size.update(player.attributes().scale(), tick.spawn().firstMove(), lies);
        size.fluidJumpThreshold(tick.fluid().jumpThreshold());
        size.flatPose(mayBeFlat());
        playerKnockbacks.applyTo(tick, size.largestBox(tick.previous(), pushed), size.minHeight(), size.maxHeight());
        playerSleep.applyBed(tick);
        onFoot.applySpin(tick);
        return dead;
    }

    // LocalPlayer.input, a new player reads no key until its level has loaded
    private void updatePreviousKeys() {
        TriState loading =
                tick.spawn().newPlayer() ? player.clientLoad().loaded().not() : TriState.FALSE;
        previousKeys.clear();
        if (!loading.isTrue()) {
            previousKeys.set(tick.keys());
        }
        if (loading.canBeTrue()) {
            previousKeys.add(Input.EMPTY);
        }
    }

    // Player.getDesiredPose, which updatePlayerPose gives a passenger as it is. The server alone starts and ends a spin
    private boolean mayRideFlat() {
        return player.spinAttack().autoSpinAttack().is(true).canBeTrue()
                || player.flags().fallFlying().is(true).canBeTrue();
    }

    private void updateRoars(@Nullable TrackedEntity driven) {
        if (tick.mover() == Mover.BOAT) {
            tick.roar().set(0.0, 0.0, 0.0);
        } else if (driven != null) {
            ravagerRoars.applyTo(tick, vehicleTick.sizeOf(driven).box(tick.current(), pushed));
        } else {
            ravagerRoars.applyTo(tick, size.largestBox(tick.current(), pushed));
        }
    }

    private void applyPlacements(ClientPlacements into) {
        GhostBlocks stoodOn = player.world().predictions().ghostBlocks();
        into.stoodOn(stoodOn.newestOpen())
                .endedUpTo(stoodOn.endedUpTo())
                .climbed(stoodOn.climbed())
                .setsBack(stoodOn.setsBack())
                .cancelled(stoodOn.takeCancelled());
    }

    // while no flag of the move sets back, the server keeps whatever the client sends
    private void applyExemptions(Tick tick) {
        long nanos = player.checks().nanos();
        Exemptions exemptions = player.exemptions();
        int unchecked = exemptions.coveredBits(Simulation.TYPES, Exempt.CHECK, nanos);
        tick.exempt(unchecked == EVERY_TYPE);
        tick.unmitigatedTypes(unchecked | exemptions.coveredBits(Simulation.TYPES, Exempt.MITIGATION, nanos));
    }
}
