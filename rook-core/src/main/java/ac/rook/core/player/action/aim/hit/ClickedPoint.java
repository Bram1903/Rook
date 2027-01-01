/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.hit;

import ac.rook.core.entity.interpolation.flight.CulledPath;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.action.aim.pick.Pick;
import ac.rook.core.ray.Ray;

public final class ClickedPoint {

    private final PossiblePosition point = new PossiblePosition();
    private boolean sent;
    private boolean hit;
    private double rounding;

    public void clear() {
        sent = false;
        hit = false;
    }

    public void set(PossiblePosition origin, double x, double y, double z, double rounding) {
        point.set(
                origin.minX() + x,
                origin.minY() + y,
                origin.minZ() + z,
                origin.maxX() + x,
                origin.maxY() + y,
                origin.maxZ() + z);
        this.rounding = rounding;
        sent = true;
    }

    public PossiblePosition set(double x, double y, double z, double rounding) {
        point.set(x, y, z, x, y, z);
        this.rounding = rounding;
        sent = true;
        return point;
    }

    public void move(CulledPath path, int culled, int to) {
        if (sent) {
            path.move(point, culled, to);
            hit = false;
        }
    }

    public void cast(Pick pick, int aim) {
        hit |= sent && pick.nearest(aim, point, rounding) != Ray.NO_HIT;
    }

    public double distance(Pick pick) {
        return sent ? pick.minDistance(point) : 0.0;
    }

    public boolean onLook() {
        return sent && hit;
    }

    public boolean offLook() {
        return sent && !hit;
    }
}
