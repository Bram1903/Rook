/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.flight;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.Attribute;

final class PlayerInPath {

    private static final double MARGIN = 1.0;
    private static final double HEIGHT = 2.0;

    private static final double HALF_WIDTH = 0.3;
    private static final double STANDING_HEIGHT = 1.8;
    private static final double CROUCHING_HEIGHT = 1.5;
    private static final double FLAT_HEIGHT = 0.6;
    private static final double OWNER_MARGIN = 1.0; // Projectile.isOutsideOwnerCollisionRange

    private final RookPlayer player;
    private final double minHitMargin;

    PlayerInPath(RookPlayer player) {
        this.player = player;
        boolean growsWithAge = player.user().protocol().isAtLeast(Release.V1_21_6); // ProjectileUtil.computeMargin
        this.minHitMargin = growsWithAge ? 0.0 : FlightPath.HIT_MARGIN;
    }

    boolean mayHit(Box path) {
        return mayBeElsewhere() || mayMeet(path, around(MARGIN, MARGIN, HEIGHT + MARGIN));
    }

    boolean mayHitOwner(PossiblePosition from, double x, double y, double z, Box path) {
        if (mayBeElsewhere()) {
            return true;
        }
        double scale = player.attributes().max(Attribute.SCALE);
        double margin = FlightPath.HIT_MARGIN + SentPosition.THRESHOLD;
        return mayEnter(from, x, y, z)
                && mayMeet(path, around(HALF_WIDTH * scale + margin, margin, STANDING_HEIGHT * scale + margin));
    }

    boolean mayHaveLeft(PossiblePosition projectile, double projectileBelow) {
        Box near = around(OWNER_MARGIN, OWNER_MARGIN, minHeight() + projectileBelow + OWNER_MARGIN);
        return mayBeElsewhere()
                || !isWithin(projectile, near, player.positions().current())
                || !isWithin(projectile, near, player.positions().previous());
    }

    private boolean mayBeElsewhere() {
        return player.teleports().pending() || player.vehicle().riding().canBeTrue();
    }

    private double minHeight() {
        double height = player.trackers().simulation().mayBeFlat() ? FLAT_HEIGHT : CROUCHING_HEIGHT;
        return height * minScale();
    }

    private double minScale() {
        return player.attributes().min(Attribute.SCALE);
    }

    private static Box around(double sideways, double below, double above) {
        return new Box(-sideways, -below, -sideways, sideways, above, sideways);
    }

    // AABB.clip meets only the sides the path goes into, so none from inside the box or away from it
    private boolean mayEnter(PossiblePosition from, double x, double y, double z) {
        double margin = minHitMargin - SentPosition.THRESHOLD;
        Box smallest = around(HALF_WIDTH * minScale() + margin, margin, minHeight() + margin);
        return mayEnter(from, x, y, z, smallest, player.positions().current())
                || mayEnter(from, x, y, z, smallest, player.positions().previous());
    }

    private static boolean mayEnter(PossiblePosition from, double x, double y, double z, Box box, SentPosition at) {
        return x > 0.0 && from.minX() <= at.x() + box.minX()
                || x < 0.0 && from.maxX() >= at.x() + box.maxX()
                || y > 0.0 && from.minY() <= at.y() + box.minY()
                || y < 0.0 && from.maxY() >= at.y() + box.maxY()
                || z > 0.0 && from.minZ() <= at.z() + box.minZ()
                || z < 0.0 && from.maxZ() >= at.z() + box.maxZ();
    }

    private boolean mayMeet(Box path, Box box) {
        return meets(path, box, player.positions().current())
                || meets(path, box, player.positions().previous());
    }

    private static boolean meets(Box path, Box box, SentPosition at) {
        return path.maxX() >= at.x() + box.minX()
                && path.minX() <= at.x() + box.maxX()
                && path.maxY() >= at.y() + box.minY()
                && path.minY() <= at.y() + box.maxY()
                && path.maxZ() >= at.z() + box.minZ()
                && path.minZ() <= at.z() + box.maxZ();
    }

    private static boolean isWithin(PossiblePosition point, Box box, SentPosition at) {
        return point.minX() > at.x() + box.minX()
                && point.maxX() < at.x() + box.maxX()
                && point.minY() > at.y() + box.minY()
                && point.maxY() < at.y() + box.maxY()
                && point.minZ() > at.z() + box.minZ()
                && point.maxZ() < at.z() + box.maxZ();
    }
}
