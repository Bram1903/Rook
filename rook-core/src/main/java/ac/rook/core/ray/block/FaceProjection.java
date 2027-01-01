/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.ray.block;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.ViewVector;
import ac.rook.core.ray.PossibleEyes;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.shape.Box;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

final class FaceProjection {

    static final double NOT_COVERED = Double.POSITIVE_INFINITY;

    private static final Comparator<Face> NEAREST = Comparator.comparingDouble(Face::distance);
    private static final int MAX_PARTS = 64;
    private static final double EDGE = 1.0E-7; // VoxelShape.findIndex: who is on the edge of a box may be outside it

    private final Axis axis;
    private final Axis across;
    private final Axis up;
    private final List<Face> faces = new ArrayList<>();

    @Getter
    private final List<BlockPosition> covering = new ArrayList<>();

    private double look;
    private double lookAcross;
    private double lookUp;
    private double front;
    private double depth;
    private double distance;
    private int parts;

    FaceProjection(Axis axis) {
        this.axis = axis;
        this.across = axis == Axis.X ? Axis.Z : Axis.X;
        this.up = axis == Axis.Y ? Axis.Z : Axis.Y;
    }

    double certainDistance(ViewVector look, PossiblePosition eye, List<BlockWall.Solid> solids) {
        start(look, eye);
        if (this.look == 0.0) {
            return NOT_COVERED;
        }
        for (int index = 0; index < solids.size(); index++) {
            add(solids.get(index));
        }
        faces.sort(NEAREST);
        double minAcross = min(eye, across) - EDGE + Math.min(0.0, depth * lookAcross);
        double maxAcross = max(eye, across) + EDGE + Math.max(0.0, depth * lookAcross);
        double minUp = min(eye, up) - EDGE + Math.min(0.0, depth * lookUp);
        double maxUp = max(eye, up) + EDGE + Math.max(0.0, depth * lookUp);
        return covers(minAcross, minUp, maxAcross, maxUp) ? distance : NOT_COVERED;
    }

    private void start(ViewVector look, PossiblePosition eye) {
        this.look = axis.choose(look.x(), look.y(), look.z());
        lookAcross = across.choose(look.x(), look.y(), look.z());
        lookUp = up.choose(look.x(), look.y(), look.z());
        front = this.look > 0.0 ? max(eye, axis) : min(eye, axis);
        depth = (max(eye, axis) - min(eye, axis)) / Math.abs(this.look);
        distance = 0.0;
        parts = 0;
        faces.clear();
        covering.clear();
    }

    // a look through the near or the far face goes through the box, unless the eye is about to leave it
    private void add(BlockWall.Solid solid) {
        Box box = solid.box();
        double min = axis.choose(box.minX(), box.minY(), box.minZ());
        double max = axis.choose(box.maxX(), box.maxY(), box.maxZ());
        addFace(solid, look > 0.0 ? min : max, 0.0);
        addFace(solid, look > 0.0 ? max : min, PossibleEyes.INSIDE);
    }

    private void addFace(BlockWall.Solid solid, double plane, double min) {
        double ahead = (plane - front) / look;
        if (ahead <= min) { // AABB.clipPoint
            return;
        }
        Box box = solid.box();
        faces.add(new Face(
                across.choose(box.minX(), box.minY(), box.minZ()) - ahead * lookAcross,
                up.choose(box.minX(), box.minY(), box.minZ()) - ahead * lookUp,
                across.choose(box.maxX(), box.maxY(), box.maxZ()) - ahead * lookAcross,
                up.choose(box.maxX(), box.maxY(), box.maxZ()) - ahead * lookUp,
                ahead + depth,
                solid.block()));
    }

    private boolean covers(double minAcross, double minUp, double maxAcross, double maxUp) {
        if (++parts > MAX_PARTS) {
            return false;
        }
        Face cut = null;
        for (int index = 0; index < faces.size(); index++) {
            Face face = faces.get(index);
            if (face.covers(minAcross, minUp, maxAcross, maxUp)) {
                distance = Math.max(distance, face.distance);
                covering.add(face.block);
                return true;
            }
            if (cut == null && face.overlaps(minAcross, minUp, maxAcross, maxUp)) {
                cut = face;
            }
        }
        if (cut == null) {
            return false;
        }
        double atAcross = cut.minAcross > minAcross ? cut.minAcross : cut.maxAcross;
        if (atAcross < maxAcross) {
            return covers(minAcross, minUp, atAcross, maxUp) && covers(atAcross, minUp, maxAcross, maxUp);
        }
        double atUp = cut.minUp > minUp ? cut.minUp : cut.maxUp;
        return covers(minAcross, minUp, maxAcross, atUp) && covers(minAcross, atUp, maxAcross, maxUp);
    }

    private static double min(PossiblePosition box, Axis axis) {
        return axis.choose(box.minX(), box.minY(), box.minZ());
    }

    private static double max(PossiblePosition box, Axis axis) {
        return axis.choose(box.maxX(), box.maxY(), box.maxZ());
    }

    private record Face(
            double minAcross, double minUp, double maxAcross, double maxUp, double distance, BlockPosition block) {

        boolean covers(double fromAcross, double fromUp, double toAcross, double toUp) {
            return minAcross <= fromAcross && maxAcross >= toAcross && minUp <= fromUp && maxUp >= toUp;
        }

        boolean overlaps(double fromAcross, double fromUp, double toAcross, double toUp) {
            return minAcross < toAcross && maxAcross > fromAcross && minUp < toUp && maxUp > fromUp;
        }
    }
}
