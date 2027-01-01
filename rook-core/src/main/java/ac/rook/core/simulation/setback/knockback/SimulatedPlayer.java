/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback.knockback;

import ac.rook.core.math.MutableBox;
import ac.rook.core.simulation.setback.SetbackGround;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.world.collision.ServerSurroundings;
import ac.rook.core.world.collision.shape.ServerColliders;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import lombok.Getter;

import java.util.List;
import java.util.stream.DoubleStream;

// Entity.move of a player that holds no key
@Getter
final class SimulatedPlayer {

    private static final List<Pose> TALLEST_FIRST = List.of(Pose.STANDING, Pose.CROUCHING, Pose.SWIMMING);
    private static final double BELOW_FEET = 1.0E-5F; // Entity.collide

    private final SetbackGround ground;
    private final ServerSurroundings surroundings;
    private final ServerColliders colliders;
    private final double stepHeight;
    private final Location at = new Location();
    private final Location target = new Location();
    private final MutableBox box = MutableBox.empty();
    private final MutableBox moved = MutableBox.empty();
    private final MutableBox area = MutableBox.empty();
    private Pose pose = Pose.STANDING;
    private double x;
    private double y;
    private double z;
    private boolean onGround;
    private boolean stoppedX;
    private boolean stoppedY;
    private boolean stoppedZ;

    SimulatedPlayer(SetbackGround ground, double stepHeight) {
        this.ground = ground;
        this.surroundings = ground.surroundings();
        this.colliders = surroundings.colliders();
        this.stepHeight = stepHeight;
    }

    // Player.updatePlayerPose
    boolean startAt(Location from) {
        for (Pose tallest : TALLEST_FIRST) {
            if (!ground.fits(from, tallest).isFalse()) {
                pose = tallest;
                place(from);
                area.set(box).expandTowards(0.0, -BELOW_FEET, 0.0);
                onGround = !colliders.collect(area) || colliders.collideY(box, -BELOW_FEET) != -BELOW_FEET;
                surroundings.findSupport(box, at.x(), at.y(), at.z());
                return ground.insideBorder(from).isTrue();
            }
        }
        return false;
    }

    private void place(Location to) {
        at.set(to);
        box.set(ground.box(at, pose));
    }

    boolean hitWall() {
        return stoppedX || stoppedZ;
    }

    void move(double motionX, double motionY, double motionZ) {
        area.set(box)
                .expandTowards(motionX, motionY, motionZ)
                .expandTowards(0.0, stepHeight, 0.0)
                .expandTowards(0.0, -BELOW_FEET, 0.0);
        if (colliders.collect(area)) {
            slide(motionX, motionY, motionZ, 0.0);
            stepUp(motionX, motionY, motionZ);
        } else {
            set(0.0, 0.0, 0.0);
        }
        stopAtBorder();
        stoppedX = x != motionX;
        stoppedY = y != motionY;
        stoppedZ = z != motionZ;
        onGround = stoppedY && motionY < 0.0;
        place(target.set(at).position(at.x() + x, at.y() + y, at.z() + z));
        surroundings.findSupport(box, at.x(), at.y(), at.z());
    }

    // Entity.collideWithShapes, from as far down as the player already went
    private void slide(double motionX, double motionY, double motionZ, double fallen) {
        moved.set(box).move(0.0, fallen, 0.0);
        y = colliders.collideY(moved, motionY);
        moved.move(0.0, y, 0.0);
        if (Math.abs(motionX) < Math.abs(motionZ)) {
            z = colliders.collideZ(moved, motionZ);
            x = colliders.collideX(moved.move(0.0, 0.0, z), motionX);
        } else {
            x = colliders.collideX(moved, motionX);
            z = colliders.collideZ(moved.move(x, 0.0, 0.0), motionZ);
        }
    }

    private void set(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    private void stepUp(double motionX, double motionY, double motionZ) {
        boolean lands = y != motionY && motionY < 0.0;
        if (stepHeight <= 0.0 || !lands && !onGround || x == motionX && z == motionZ) {
            return;
        }
        double walkedX = x;
        double walkedY = y;
        double walkedZ = z;
        double fallen = lands ? walkedY : 0.0;
        for (double height : stepHeights(box.minY() + fallen, walkedY)) {
            slide(motionX, height, motionZ, fallen);
            if (x * x + z * z > walkedX * walkedX + walkedZ * walkedZ) {
                y += fallen;
                return;
            }
        }
        set(walkedX, walkedY, walkedZ);
    }

    // Entity.collectCandidateStepUpHeights
    private double[] stepHeights(double feet, double walkedY) {
        return colliders.boxes().stream()
                .flatMapToDouble(part -> DoubleStream.of(part.minY(), part.maxY()))
                .map(height -> (float) (height - feet))
                .filter(height -> height >= 0.0 && height <= stepHeight && height != (float) walkedY)
                .distinct()
                .sorted()
                .toArray();
    }

    private void stopAtBorder() {
        if (!ground.insideBorder(target.set(at).position(at.x() + x, at.y(), at.z()))
                .isTrue()) {
            x = 0.0;
        }
        if (!ground.insideBorder(target.set(at).position(at.x() + x, at.y(), at.z() + z))
                .isTrue()) {
            z = 0.0;
        }
    }
}
