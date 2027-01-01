/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.ray;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.ViewVector;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.rotation.Sine;
import lombok.AccessLevel;
import lombok.Getter;

@Getter
public final class Ray {

    public static final double NO_HIT = BoxClip.NO_HIT;

    private static final double CLIP_EDGE = 1.0E-7; // AABB.clipPoint
    private static final double INSIDE_PART = 0.001; // VoxelShape.clip

    private final PossibleEyes eyes = new PossibleEyes();
    private final ViewVector look;

    @Getter(AccessLevel.NONE)
    private final BoxClip clip = new BoxClip();

    @Getter(AccessLevel.NONE)
    private double insideDistance;

    public Ray(Sine sine) {
        this.look = new ViewVector(sine);
    }

    public void look(float pitch, float yaw) {
        look.calculate(pitch, yaw);
    }

    public void range(double range) {
        insideDistance = range * INSIDE_PART;
    }

    public double nearest(PossiblePosition target, double inflation) {
        double nearest = NO_HIT;
        for (int eye = 0; eye < eyes.count(); eye++) {
            nearest = Math.min(nearest, nearest(eye, target, inflation));
        }
        return nearest;
    }

    public double nearest(int eye, PossiblePosition target, double inflation) {
        return look.distance(clip(eye, target, inflation + CLIP_EDGE).nearest());
    }

    public double lastExit(int eye, PossiblePosition target) {
        return look.distance(clip(eye, target, -CLIP_EDGE).lastExit());
    }

    private BoxClip clip(int eye, PossiblePosition target, double inflation) {
        return clip.set(eyes.at(eye), look, target, inflation);
    }

    public double certainDistance(int eye, PossiblePosition target) {
        return look.distance(clip(eye, target, -CLIP_EDGE).certainDistance());
    }

    // VoxelShape.clip: an eye in a block hits it a thousandth further along its look, and only where that is in it
    public double certainBlockDistance(int eye, PossiblePosition target) {
        double distance = certainDistance(eye, target);
        double certain = distance > 0.0
                ? distance
                : look.distance(clip(eye, target, -PossibleEyes.INSIDE).certainDistance());
        return Math.max(certain, insideDistance);
    }

    public boolean mayHitFace(int eye, PossiblePosition target, Direction face) {
        return clip(eye, target, PossibleEyes.INSIDE).nearest() == 0.0
                || clip(eye, target, CLIP_EDGE).mayHitFace(face);
    }

    public void expand(PossiblePosition box, double distance) {
        for (int eye = 0; eye < eyes.count(); eye++) {
            expand(eye, box, distance);
        }
    }

    public PossiblePosition eyeBefore(PossiblePosition target, int eye, PossiblePosition box, double distance) {
        bounds(target, box.clear(), -distance);
        return box.inflate(CLIP_EDGE).intersect(eyes.at(eye));
    }

    private void expand(int eye, PossiblePosition box, double distance) {
        bounds(eyes.at(eye), box, distance);
    }

    public PossiblePosition bounds(PossiblePosition from, PossiblePosition box, double distance) {
        double x = look.x() * distance;
        double y = look.y() * distance;
        double z = look.z() * distance;
        box.include(from);
        box.include(from.minX() + x, from.minY() + y, from.minZ() + z);
        return box.include(from.maxX() + x, from.maxY() + y, from.maxZ() + z);
    }

    @Override
    public String toString() {
        return "look " + look.x() + ' ' + look.y() + ' ' + look.z() + ", " + eyes;
    }
}
