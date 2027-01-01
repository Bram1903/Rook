/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.pick;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.ViewVector;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.aim.eye.EyePositions;
import ac.rook.core.player.action.aim.pick.rotation.BoatRotation;
import ac.rook.core.player.action.aim.pick.rotation.RiderHeadYaw;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.ray.PossibleEyes;
import ac.rook.core.ray.Ray;
import ac.rook.core.ray.block.BlockOutline;
import ac.rook.core.ray.block.BlockTraversal;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.rotation.Sine;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.entity.Attribute;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

// Minecraft.tick picks once, before handleKeybinds, and every click of the tick acts on that pick. An aim is one
// possible eye with one possible yaw
public final class Pick {

    private static final int NO_ENTITY = Integer.MIN_VALUE;

    private final RookPlayer player;

    @Getter
    private final EyePositions eyes;

    private final RiderHeadYaw riderHeadYaw;
    private final BoatRotation boatRotation;
    private final Ray ray;
    private final BlockOutline outline;
    private final BlockTraversal traversal = new BlockTraversal();
    private final List<FirstBlock> firstBlocks = new ArrayList<>();
    private final FirstBlock firstOfWideEye = new FirstBlock();
    private final List<FirstEntity> firstEntities = new ArrayList<>();
    private final FirstEntity firstBehind = new FirstEntity();
    private final NearEntities near;
    private final NearEntities widerNear;
    private final PossiblePosition bounds = new PossiblePosition();
    private final PossiblePosition target = new PossiblePosition();
    private long tick = -1;
    private boolean looked;
    private float pitch;
    private float yaw;
    private float headYaw;
    private float turnedYaw;

    @Getter
    private int aims;

    private double range;
    private double minRange;

    public Pick(RookPlayer player) {
        this.player = player;
        this.eyes = new EyePositions(player);
        this.riderHeadYaw = new RiderHeadYaw(player);
        this.boatRotation = new BoatRotation(player);
        this.outline = new BlockOutline(player.world().moving());
        this.ray = new Ray(Sine.of(player.user().protocol()));
        this.near = new NearEntities(player.entities());
        this.widerNear = new NearEntities(player.entities());
    }

    public void start(long tick) {
        if (this.tick == tick) {
            return;
        }
        this.tick = tick;
        looked = false;
        eyes.applyTo(ray.eyes(), tick);
    }

    public PossibleEyes eyes(long tick) {
        start(tick);
        return ray.eyes();
    }

    public void look(long tick) {
        start(tick);
        if (looked) {
            return;
        }
        looked = true;
        SentPosition sent = player.positions().current();
        pitch = sent.pitch();
        yaw = sent.yaw() - boatRotation.degrees();
        headYaw = headYaw(yaw);
        ray.look(pitch, yaw);
        turnedYaw = yaw;
        aims = headYaw == yaw ? ray.eyes().count() : 2 * ray.eyes().count();
        range = Math.max(
                player.attributes().max(Attribute.BLOCK_INTERACTION_RANGE),
                player.attributes().max(Attribute.ENTITY_INTERACTION_RANGE));
        ray.range(range);
        minRange = MinRange.of(player.inventory());
        for (int index = 0; index < firstBlocks.size(); index++) {
            firstBlocks.get(index).clear();
        }
        for (int index = 0; index < firstEntities.size(); index++) {
            firstEntities.get(index).clear();
        }
        near.clear();
        widerNear.clear();
    }

    // AbstractBoat.positionRider, how far the vehicle rotated the player behind the uses of this tick
    public float vehicleRotation() {
        return boatRotation.degrees();
    }

    public boolean rotatedByVehicle() {
        return boatRotation.unknown();
    }

    // LivingEntity.yHeadRot, which an item with an attack range picks along
    private float headYaw(float lookYaw) {
        boolean mayBeAlong = riderHeadYaw.mayBePickedAlong() || MinRange.mayApply(player.inventory());
        return mayBeAlong ? player.positions().previous().yaw() : lookYaw;
    }

    public void tickEnd() {
        eyes.tickEnd();
    }

    public double minDistance(PossiblePosition target) {
        return ray.eyes().minDistance(target);
    }

    public double minSentDistance(PossiblePosition target) {
        return ray.eyes().minSentDistance(target);
    }

    public double maxDistance(PossiblePosition target) {
        return ray.eyes().maxDistance(target);
    }

    public double minDistance(PossibleBlock block, int x, int y, int z) {
        return outline.minDistance(ray, block, x, y, z);
    }

    public boolean maySeeFace(PossibleBlock block, int x, int y, int z, Direction face) {
        return outline.maySeeFace(ray, block, x, y, z, face);
    }

    public boolean maySeeFaceWithin(int x, int y, int z, Direction face) {
        return ray.eyes().maySeeFaceWithin(target.set(x, y, z, x + 1.0, y + 1.0, z + 1.0), face);
    }

    public double nearest(int aim, PossiblePosition target, double grown) {
        return ray.nearest(eye(aim), target, grown);
    }

    // whether it looks from a place the server does not know of
    public boolean unsent(int aim) {
        return ray.eyes().unsent(aim % ray.eyes().count());
    }

    public ViewVector viewVector(int aim) {
        eye(aim);
        return ray.look();
    }

    private int eye(int aim) {
        int eyeCount = ray.eyes().count();
        turn(aim < eyeCount ? yaw : headYaw);
        return aim % eyeCount;
    }

    private void turn(float toYaw) {
        if (toYaw != turnedYaw) {
            ray.look(pitch, toYaw);
            turnedYaw = toYaw;
        }
    }

    public double nearest(int aim, PossibleBlock block, int x, int y, int z) {
        return outline.nearest(ray, eye(aim), block, x, y, z);
    }

    public double certainDistance(int aim, PossibleBlock block, int x, int y, int z) {
        return outline.certainDistance(ray, eye(aim), player.world().certainOutline(block, x, y, z), x, y, z);
    }

    public boolean mayHitFace(int aim, PossibleBlock block, int x, int y, int z, Direction face) {
        return outline.mayHitFace(ray, eye(aim), block, x, y, z, face);
    }

    public @Nullable Identifier stopBeforeEntity(
            int aim, double distance, PossiblePosition box, double grown, int entity, IgnoredEntities ignored) {
        Identifier block = blockBefore(aim, distance, box, grown);
        return block != null ? block : entityBefore(aim, distance, entity, ignored);
    }

    public @Nullable Identifier blockBefore(int aim, double distance, PossiblePosition box, double grown) {
        target.set(box).inflate(grown);
        BlockState block = firstBlockBefore(target, aim).before(distance, target, ray.look());
        return block != null ? block.type().identifier() : null;
    }

    private FirstBlock firstBlockBefore(PossiblePosition target, int aim) {
        int eye = eye(aim);
        if (!ray.eyes().at(eye).tooWide()) {
            return firstBlock(aim);
        }
        firstOfWideEye.walkTo(target, player.world(), ray, eye, range);
        return firstOfWideEye;
    }

    private FirstBlock firstBlock(int aim) {
        while (firstBlocks.size() <= aim) {
            firstBlocks.add(new FirstBlock());
        }
        FirstBlock first = firstBlocks.get(aim);
        first.walk(player.world(), outline, traversal, ray, eye(aim), range);
        return first;
    }

    private @Nullable Identifier entityBefore(int aim, double distance, int target, IgnoredEntities ignored) {
        while (firstEntities.size() <= aim) {
            firstEntities.add(new FirstEntity());
        }
        FirstEntity first = firstEntities.get(aim);
        first.walk(near(), ray, eye(aim), tick, minRange, IgnoredEntities.NONE);
        TrackedEntity entity = first.before(distance);
        if (entity != null && ignored.ignores(entity)) {
            firstBehind.clear();
            firstBehind.walk(near(), ray, eye(aim), tick, minRange, ignored);
            entity = firstBehind.before(distance);
        }
        return entity == null || entity.id() == target ? null : entity.type().identifier();
    }

    private List<TrackedEntity> near() {
        if (!near.current()) {
            near.update(bounds(), player.vehicle());
        }
        return near.list();
    }

    private PossiblePosition bounds() {
        bounds.clear();
        turn(yaw);
        ray.expand(bounds, range);
        turn(headYaw);
        ray.expand(bounds, range);
        return bounds;
    }

    public @Nullable Identifier pendingBlockBefore(int aim, double distance) {
        PacketWorld world = player.world();
        if (!world.blocksPending()) {
            return null;
        }
        int eye = eye(aim);
        traversal.start(ray, eye, distance);
        while (traversal.next()) {
            int x = traversal.x();
            int y = traversal.y();
            int z = traversal.z();
            BlockState block = world.pendingBlock(x, y, z);
            if (block != null
                    && block.outlineShape() != null
                    && outline.certainDistance(ray, eye, block, x, y, z) < distance) {
                return block.type().identifier();
            }
        }
        return null;
    }

    // BlockGetter.traverseBlocks: a shape that sticks out of its block is met before the block beyond
    public @Nullable Identifier stopBeforeBlock(
            int aim, double distance, int x, int y, int z, IgnoredEntities ignored) {
        target.set(x, y, z, x + 1.0, y + 1.0, z + 1.0);
        FirstBlock first = firstBlockBefore(target, aim);
        double left = Math.min(distance, ray.lastExit(eye(aim), target));
        BlockState block = first.at(x, y, z) ? null : first.before(left, target, ray.look());
        return block != null ? block.type().identifier() : entityBefore(aim, distance, NO_ENTITY, ignored);
    }

    // Entity.pick, whose view vector is not exactly one long
    public boolean certainlyAtBlock(int aim, double within, Predicate<BlockPosition> condition) {
        FirstBlock first = firstBlock(aim);
        if (!first.certainly(viewVector(aim).distance(within), condition)
                || first.mayStopBefore(player.world(), outline, ray, eye(aim), condition.negate())) {
            return false;
        }
        if (!widerNear.current()) {
            widerNear.update(bounds().inflate(NearEntities.PICK_RADIUS), player.vehicle());
        }
        return !widerNear.mayHit(ray, eye(aim), within);
    }
}
