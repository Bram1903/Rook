/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.hit.cast;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.action.aim.pick.IgnoredEntities;
import ac.rook.core.player.action.aim.pick.Pick;
import ac.rook.core.player.action.block.hit.BlockHit;
import ac.rook.core.player.action.block.hit.BlockHitReason;
import ac.rook.core.player.action.block.hit.DigPick;
import ac.rook.core.ray.Ray;
import ac.rook.core.ray.block.BlockOutline;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.border.WorldBorder;
import ac.rook.core.world.change.moving.MovingBlocks;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.block.BlockHitResult;

public final class BlockCast {

    private static final double INSIDE = 0.01;
    private static final double MAX_INSIDE = 0.065; // a thousandth of the farthest AttackRange

    private final Pick pick;
    private final BlockOutline outline;

    public BlockCast(Pick pick, MovingBlocks moving) {
        this.pick = pick;
        this.outline = new BlockOutline(moving);
    }

    // CollisionGetter.clipIncludingBorder: a look past the border ends on it, and names whatever block is there
    public void cutOff(BlockHit hit, WorldBorder border, BlockHitResult result) {
        PossiblePosition at = setPoint(hit, result);
        hit.cutOff(true).offBorder(!border.mayCutOffAt(at, hit.behindBorder()));
    }

    public void fromPosition(BlockHit hit) {
        if (hit.cutOff()) {
            hit.minDistance(hit.point().distance(pick));
            return;
        }
        hit.withoutOutline(BlockOutline.certainlyEmpty(hit.block()));
        hit.minDistance(pick.minDistance(hit.block(), hit.x(), hit.y(), hit.z()));
        hit.faceHidden(!hit.withoutOutline() && !maySeeFace(hit));
    }

    private boolean maySeeFace(BlockHit hit) {
        if (hit.faceUnknown() == BlockHitReason.INTERACTION_SHAPE) {
            return pick.maySeeFaceWithin(hit.x(), hit.y(), hit.z(), hit.face());
        }
        return hit.faceUnknown() != null || pick.maySeeFace(hit.block(), hit.x(), hit.y(), hit.z(), hit.face());
    }

    // VoxelShape.clip: an eye inside the shape hits a thousandth along its look, on no face
    public void updatePoint(BlockHit hit, BlockHitResult result) {
        if (hit.cutOff()) {
            return;
        }
        setPoint(hit, result);
        if (hit.faceUnknown() != null || BlockOutline.hasSidesOfFullBlock(hit.block())) {
            return;
        }
        boolean nearIt = hit.minDistance() <= INSIDE;
        if (result.inside()) {
            boolean fromInside = nearIt && hit.point().distance(pick) <= MAX_INSIDE;
            hit.offFace(fromInside ? 0.0 : Double.POSITIVE_INFINITY);
        } else {
            hit.offFace(outline.distanceToFace(
                    hit.block(), hit.x(), hit.y(), hit.z(), hit.face(), result.cursorPosition()));
        }
    }

    public void alongLook(BlockHit hit) {
        pick.look(hit.tick());
        for (int aim = 0; aim < pick.aims(); aim++) {
            hit.point().cast(pick, aim);
            double distance = distance(hit, aim);
            if (distance == Ray.NO_HIT) {
                continue;
            }
            Identifier before = pick.stopBeforeBlock(aim, distance, hit.x(), hit.y(), hit.z(), hit.ignored());
            if (before != null) {
                hit.stoppedBy(before);
                continue;
            }
            hit.nearest(Math.min(hit.nearest(), hit.cutOff() ? hit.minDistance() : distance));
            boolean hitsFace = hitsFace(hit, aim);
            hit.faceHit(hit.faceHit() || hitsFace);
            if (hitsFace && distance < hit.range()) {
                hit.hitFrom(pick.unsent(aim));
            }
        }
    }

    public void alongLook(DigPick digPick, PossibleBlock dug, int x, int y, int z) {
        pick.look(digPick.tick());
        for (int aim = 0; aim < pick.aims(); aim++) {
            double distance = pick.nearest(aim, dug, x, y, z);
            if (distance < digPick.range()
                    && pick.stopBeforeBlock(aim, distance, x, y, z, IgnoredEntities.NONE) == null) {
                digPick.picked();
                if (pick.certainDistance(aim, dug, x, y, z) >= digPick.range()) {
                    digPick.missed();
                }
            } else {
                digPick.missed();
            }
        }
    }

    private double distance(BlockHit hit, int aim) {
        return hit.cutOff()
                ? pick.nearest(aim, hit.behindBorder(), BlockHit.ROUNDING)
                : pick.nearest(aim, hit.block(), hit.x(), hit.y(), hit.z());
    }

    private boolean hitsFace(BlockHit hit, int aim) {
        return hit.cutOff() || pick.mayHitFace(aim, hit.block(), hit.x(), hit.y(), hit.z(), hit.face());
    }

    private static PossiblePosition setPoint(BlockHit hit, BlockHitResult result) {
        Vector3f cursor = result.cursorPosition();
        return hit.point()
                .set(
                        hit.x() + (double) cursor.x(),
                        hit.y() + (double) cursor.y(),
                        hit.z() + (double) cursor.z(),
                        BlockHit.ROUNDING);
    }
}
