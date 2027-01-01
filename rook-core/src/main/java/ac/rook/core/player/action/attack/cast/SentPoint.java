/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack.cast;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.dimensions.TrackedDimensions;
import ac.rook.core.entity.interpolation.InterpolatedTypes;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.action.aim.hit.ClickedPoint;
import ac.rook.core.player.action.attack.hit.EntityHit;
import ac.rook.core.player.action.attack.hit.EntityReach;
import ac.rook.core.player.action.attack.hit.HitPoint;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;

public final class SentPoint {

    private static final double ROUNDING = 1.0E-4;

    private SentPoint() {}

    public static void update(Interact packet, TrackedEntity target, EntityHit hit) {
        PossiblePosition position = new PossiblePosition(target.clientPosition(hit.tick()));
        hit.culledPath().move(position, 0, hit.culledTicks());
        TrackedDimensions size = target.dimensions();
        HitPoint point = hit.point();
        EntityReach reach = hit.reach();
        point.sent().set(position, packet.x(), packet.y(), packet.z(), rounding(packet));
        point.marginKnown(
                reach.marginCertain() && size.sizeCount() == 1 && !InterpolatedTypes.attachedToBlock(target.type()));
        if (reach.pickMayUseItem() && point.marginKnown()) {
            beforeMargin(packet, size.box(0), reach.margin(), position, point.beforeMargin());
        }
    }

    // floats, and from 26.1 LpVec3.pack, whose steps grow with the largest part
    public static double rounding(Interact packet) {
        double largest = Math.max(Math.abs(packet.x()), Math.max(Math.abs(packet.y()), Math.abs(packet.z())));
        return ROUNDING * Math.max(1.0, largest);
    }

    // ProjectileUtil.getManyEntityHitResult: a look that meets only the margin around the box sends the point of the
    // box on the way from there to its center
    private static void beforeMargin(
            Interact packet, Box box, double margin, PossiblePosition position, ClickedPoint into) {
        double centerX = box.centerX();
        double centerY = box.centerY();
        double centerZ = box.centerZ();
        double x = packet.x() - centerX;
        double y = packet.y() - centerY;
        double z = packet.z() - centerZ;
        double rounding = rounding(packet);
        boolean onBox = Math.abs(x) >= box.maxX() - centerX - rounding
                || Math.abs(y) >= box.maxY() - centerY - rounding
                || Math.abs(z) >= box.maxZ() - centerZ - rounding;
        if (!onBox) {
            return;
        }
        double outward = Math.min(
                (box.maxX() - centerX + margin) / Math.abs(x),
                Math.min((box.maxY() - centerY + margin) / Math.abs(y), (box.maxZ() - centerZ + margin) / Math.abs(z)));
        into.set(position, centerX + x * outward, centerY + y * outward, centerZ + z * outward, rounding * outward);
    }
}
