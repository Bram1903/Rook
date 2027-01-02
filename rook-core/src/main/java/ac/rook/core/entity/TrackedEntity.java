/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity;

import ac.rook.core.entity.dimensions.TrackedDimensions;
import ac.rook.core.entity.info.PlayerInfo;
import ac.rook.core.entity.interpolation.InterpolatedTypes;
import ac.rook.core.entity.position.EntityPosition;
import ac.rook.core.entity.riding.MountGround;
import ac.rook.core.entity.riding.Riding;
import ac.rook.core.entity.tracker.PlayerContext;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.player.replica.vehicle.mount.HeldRod;
import ac.rook.core.player.replica.vehicle.mount.Mount;
import ac.rook.core.player.replica.vehicle.mount.Steering;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.AddEntity;
import ac.rook.protocol.world.entity.EntityKind;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.field.entity.Entity;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

@Getter
public final class TrackedEntity {

    private final int id;
    private final UUID uniqueId;
    private final EntityType type;
    private final boolean boat;
    private final boolean minecart;
    private final boolean mayFollowTrack;
    private final boolean attackable;
    private final TrackedDimensions dimensions;
    private final Riding riding;
    private final EntityPosition position;
    private final EntityContact contact;
    private final boolean stopsPick;
    private final boolean movesBounded;

    @Getter(AccessLevel.NONE)
    private final @Nullable SplitState<Boolean> noGravity;

    @Getter(AccessLevel.NONE)
    private final PossiblePosition attachedAt = new PossiblePosition();

    private final @Nullable MountGround ground;

    @Setter(AccessLevel.PUBLIC)
    private TriState present = TriState.UNKNOWN;

    @Getter(AccessLevel.NONE)
    private @Nullable SplitState<Boolean> removed; // null for what the server has not removed

    @Getter(AccessLevel.NONE)
    private @Nullable SplitState<Boolean> dying;

    @Setter(AccessLevel.PUBLIC)
    private @Nullable Mount mount;

    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.PUBLIC)
    private @Nullable PlayerInfo playerInfo;

    @Getter(AccessLevel.NONE)
    private @Nullable SplitState<Boolean> pushesPlayer;

    @Getter(AccessLevel.NONE)
    int index;

    @Getter(AccessLevel.NONE)
    boolean near;

    public TrackedEntity(AddEntity added, EntityType type, PlayerContext player) {
        InterpolatedTypes interpolatedTypes = player.interpolatedTypes();
        boolean drivable = player.ridingRules().mayHaveControllingPassenger(type);

        this.id = added.entityId();
        this.uniqueId = added.uuid();
        this.type = type;
        this.boat = interpolatedTypes.boat(type);
        this.minecart = interpolatedTypes.minecart(type);
        this.mayFollowTrack = interpolatedTypes.mayFollowTrack(type);
        this.attackable = player.data().isOfKind(type, EntityKind.LIVING) || EntityType.END_CRYSTAL.equals(type);
        this.dimensions =
                new TrackedDimensions(type, player.data(), player.transactions(), player.ticks(), added.direction());
        this.riding = new Riding(player, type, id, dimensions);
        this.position = new EntityPosition(type, added, player, riding, dimensions);
        this.contact = EntityContact.of(type, interpolatedTypes);
        this.stopsPick = PickableTypes.stopsPick(type, interpolatedTypes);
        this.movesBounded = PickableTypes.movesBounded(type, interpolatedTypes);
        this.noGravity = drivable ? player.transactions().splitState(false) : null;
        this.ground = drivable ? new MountGround(player.transactions()) : null;
    }

    public void startRemoval(Transactions transactions) {
        present = TriState.UNKNOWN;
        removed = transactions.splitState(false);
        removed.set(true);
    }

    // UNKNOWN from its removal on, until the client has none
    public TriState present() {
        return removed == null ? present : present.and(removed.is(false));
    }

    // EntitySelector.pushableBy
    public TriState pushesPlayer() {
        if (contact == EntityContact.STOPS_BOATS) {
            return TriState.FALSE;
        }
        return pushesPlayer == null ? TriState.TRUE : pushesPlayer.is(true);
    }

    public void pushesPlayer(boolean pushes, Transactions transactions) {
        if (pushesPlayer == null) {
            if (pushes) {
                return;
            }
            pushesPlayer = transactions.splitState(true);
        }
        if (pushes != pushesPlayer.newest()) {
            pushesPlayer.set(pushes);
        }
    }

    // Entity.getScoreboardName
    public String scoreboardName() {
        return playerInfo == null ? uniqueId.toString() : playerInfo.name();
    }

    // Entity.isSpectator
    public TriState spectator() {
        return playerInfo == null ? TriState.FALSE : playerInfo.spectator();
    }

    public boolean drivenOnServer(Steering steering) {
        return riding.drivenByPlayerOnServer()
                && (mount == null || !mount.unsteerableOnServer() && !steering.lacksRodOnServer(mount));
    }

    public boolean steeredOnServer(Steering steering) {
        return boat
                || mount != null
                        && dying().isFalse()
                        && mount.steerableOnServer()
                        && steering.mayHoldRodOnServer(mount);
    }

    public @Nullable HeldRod heldRod(Steering steering) {
        return mount != null && mount.state().steeredWith() != null ? new HeldRod(steering, mount) : null;
    }

    // LivingEntity.isDeadOrDying
    public TriState dying() {
        return dying == null ? TriState.FALSE : dying.is(true);
    }

    // LivingEntity.handleEntityEvent
    public void died(Transactions transactions) {
        if (dying == null) {
            dying = transactions.splitState(false);
        }
        dying.set(true);
    }

    // Entity.isNoGravity
    public TriState noGravity() {
        return noGravity == null ? TriState.FALSE : noGravity.is(true);
    }

    public void updateGravity(EntityData data) {
        Boolean sent = noGravity == null ? null : data.get(Entity.NO_GRAVITY);
        if (sent != null) {
            noGravity.set(sent);
        }
    }

    public boolean boatOrMinecart() {
        return boat || minecart;
    }

    public Box boundingBox() {
        return dimensions.boundingBox(position.now());
    }

    public Box boundingBox(long tick) {
        return dimensions.boundingBox(position.at(tick));
    }

    public PossiblePosition boundingBox(long tick, PossiblePosition into) {
        return dimensions.boundingBox(position.at(tick), into);
    }

    public PossiblePosition largestBox(PossiblePosition into) {
        return dimensions.largestBox(position.bounds(), EntityPosition.PISTON_PUSH, into);
    }

    // AbstractBoat.push, by the feet of the player
    boolean pushesNoneAbove(PossiblePosition standing, AxisAlignedBox box) {
        return contact == EntityContact.BOAT && box.minY() > standing.maxY() + SentPosition.THRESHOLD;
    }

    boolean certainlyPushes(AxisAlignedBox box, MutableBox reached) {
        boolean mayPassBy = contact != EntityContact.CROWDS && contact != EntityContact.BOAT;
        if (mayPassBy
                || !pushesPlayer().isTrue()
                || !present().isTrue()
                || !dying().isFalse()
                || !spectator().isFalse()) {
            return false;
        }
        PossiblePosition at = position.standing().unpushedPosition();
        if (at == null) {
            return false;
        }
        return contact == EntityContact.BOAT
                ? boatCertainlyPushes(at, box, reached)
                : dimensions.certainlyMeets(at, box);
    }

    // AbstractBoat.push, nobody above its floor
    private boolean boatCertainlyPushes(PossiblePosition at, AxisAlignedBox box, MutableBox reached) {
        double reach = contact.pushReach();
        double feet = box.minY() - SentPosition.THRESHOLD;
        reached.set(box).inflate(reach, EntityContact.BOAT_PUSH_HEIGHT, reach);
        return feet <= at.minY() && dimensions.certainlyMeets(at, reached);
    }

    public @Nullable PossiblePosition certainBox(long tick, PossiblePosition into) {
        PossiblePosition at = movesBounded ? position.standing().unpushedBounds() : position.at(tick);
        return stopsPick && at != null ? dimensions.certainBox(at, into) : null;
    }

    public boolean recentBox(long sinceNanos, PossiblePosition into) {
        if (!position.serverPositionsSince(sinceNanos, into)) {
            return false;
        }
        dimensions.boundingBox(into, into);
        return true;
    }

    public Box currentPosition() {
        return clientPosition(position.now(), attachedAt).toBox();
    }

    private PossiblePosition clientPosition(PossiblePosition at, PossiblePosition into) {
        return InterpolatedTypes.attachedToBlock(type) ? dimensions.attachedPosition(at, into) : at;
    }

    public PossiblePosition clientPosition(long tick) {
        return clientPosition(position.at(tick), attachedAt);
    }

    public Box interpolatedPosition() {
        return InterpolatedTypes.attachedToBlock(type) ? currentPosition() : position.interpolatedPosition();
    }

    public int handlers() {
        return position.handlers();
    }

    void onApproach(@Nullable Runnable listener) {
        position.onApproach(listener);
        dimensions.onSizeChange(listener);
        riding.onVehicleChange(listener);
    }

    boolean isClearOf(AxisAlignedBox box) {
        return !riding.mayRide() && position.isClearOf(box);
    }
}
