/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions.attachment.passenger;

import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.dimensions.attachment.Seating;

public final class CamelPassenger implements PassengerRule {
    private static final float DRIVER = 0.5F;
    private static final float BEHIND = -0.7F;
    private static final float ANIMAL = 0.2F;
    private static final float SITTING_HEIGHT_DIFFERENCE = 1.43F;
    private static final float BOTTOM = 0.2F;
    private static final float SIT_OFFSET = 0.375F;
    private static final double AGE_SIT_OFFSET = 0.375;
    private static final double BABY_SIT_OFFSET = 0.09375;
    private static final int SIT_DOWN_TICKS = 40;
    private static final int STAND_UP_TICKS = 52;

    private final boolean sitOffsetByAge;

    public CamelPassenger(boolean sitOffsetByAge) {
        this.sitOffsetByAge = sitOffsetByAge;
    }

    @Override
    public Vector3d point(Seating seating) {
        boolean driver = seating.seat().index() == 0;
        float offset = DRIVER;
        float height = (float) bodyHeight(seating, driver);
        if (seating.seat().count() > 1) {
            if (!driver) {
                offset = BEHIND;
            }
            if (seating.animal()) {
                offset += ANIMAL;
            }
        }
        return Vector3d.of(0.0, height, offset * seating.scale());
    }

    private double bodyHeight(Seating seating, boolean front) {
        float scale = seating.scale();
        double base = sitOffsetByAge
                ? seating.dimensions().height() - (seating.context().baby() ? BABY_SIT_OFFSET : AGE_SIT_OFFSET)
                : seating.dimensions().height() - SIT_OFFSET * scale;
        float sittingHeightDifference = scale * SITTING_HEIGHT_DIFFERENCE;
        float verticalDrop = sittingHeightDifference - scale * BOTTOM;
        float bottomPoint = sittingHeightDifference - verticalDrop;
        boolean sitting = seating.pose().equals(Pose.SITTING);
        long poseTime = seating.context().poseTime();
        int duration = sitting ? SIT_DOWN_TICKS : STAND_UP_TICKS;
        boolean inTransition = poseTime < duration;
        if (inTransition) {
            int halfPoint;
            float flexPointOffset;
            if (sitting) {
                halfPoint = 28;
                flexPointOffset = front ? 0.5F : 0.1F;
            } else {
                halfPoint = front ? 24 : 32;
                flexPointOffset = front ? 0.6F : 0.35F;
            }
            float time = Math.clamp((float) poseTime + 0.0F, 0.0F, duration);
            boolean firstPart = time < halfPoint;
            float part = firstPart ? time / halfPoint : (time - halfPoint) / (duration - halfPoint);
            float flexPoint = sittingHeightDifference - flexPointOffset * verticalDrop;
            base += sitting
                    ? lerp(part, firstPart ? sittingHeightDifference : flexPoint, firstPart ? flexPoint : bottomPoint)
                    : lerp(
                            part,
                            firstPart ? bottomPoint - sittingHeightDifference : bottomPoint - flexPoint,
                            firstPart ? bottomPoint - flexPoint : 0.0F);
        }
        if (sitting && !inTransition) {
            base += bottomPoint;
        }
        return base;
    }

    private static float lerp(float delta, float start, float end) {
        return start + delta * (end - start);
    }
}
