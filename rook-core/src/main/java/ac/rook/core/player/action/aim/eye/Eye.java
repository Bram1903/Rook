/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.eye;

import ac.rook.core.player.replica.status.attributes.AppliedScale;
import ac.rook.core.ray.PossibleEyes;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.dimensions.EntityDimensions;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public final class Eye {

    // Player.POSES, Avatar's from 1.21.9. A sleeper and a dying player are left out: the client puts up the bed's chat
    // or the death screen, and Minecraft.tick handles no key under a screen
    private static final List<Pose> POSES =
            List.of(Pose.STANDING, Pose.CROUCHING, Pose.SWIMMING, Pose.FALL_FLYING, Pose.SPIN_ATTACK);
    private static final int UPRIGHT_POSES = 2; // the first two, and the others share one height
    private static final int SCALES = 2;

    private final GameData data;
    private final AppliedScale scale;
    private final double[] scales = new double[SCALES];
    private final double[][] heights = new double[SCALES][];
    private int nextSlot;

    public Eye(GameData data, AppliedScale scale) {
        this.data = data;
        this.scale = scale;

        Arrays.fill(scales, Double.NaN);
    }

    public int possibleCount() {
        int count = 0;
        for (int index = 0; index < scale.possibleCount(); index++) {
            count += heights(scale.possible(index)).length;
        }
        return count;
    }

    private double[] heights(double at) {
        for (int slot = 0; slot < SCALES; slot++) {
            if (Double.compare(scales[slot], at) == 0) {
                return heights[slot];
            }
        }
        int slot = nextSlot;
        nextSlot = (nextSlot + 1) % SCALES;
        scales[slot] = at;
        ScaledPlayer scaled = new ScaledPlayer(at);
        heights[slot] = POSES.stream()
                .mapToDouble(pose -> sizeOf(pose, scaled).eyeHeight())
                .distinct()
                .toArray();
        return heights[slot];
    }

    public double possible(int index) {
        int rest = index;
        for (int each = 0; each < scale.possibleCount(); each++) {
            double[] atScale = heights(scale.possible(each));
            if (rest < atScale.length) {
                return atScale[rest];
            }
            rest -= atScale.length;
        }
        throw new IndexOutOfBoundsException(index);
    }

    void addTo(PossibleEyes eyes, boolean mayBeCrouching, boolean mayBeFlat) {
        for (int each = 0; each < scale.possibleCount(); each++) {
            double[] atScale = heights(scale.possible(each));
            int upright = mayBeCrouching ? UPRIGHT_POSES : 1;
            int count = mayBeFlat ? atScale.length : Math.min(upright, atScale.length);
            for (int index = 0; index < count; index++) {
                eyes.addHeight(atScale[index]);
            }
        }
    }

    void addTo(PossibleEyes eyes, Pose pose) {
        int index = Math.min(POSES.indexOf(pose), UPRIGHT_POSES);
        for (int each = 0; each < scale.possibleCount(); each++) {
            eyes.addHeight(heights(scale.possible(each))[index]);
        }
    }

    // LivingEntity.refreshDirtyAttributes scales a new player at the end of its first tick
    void addUnscaled(PossibleEyes eyes) {
        for (double height : heights(1.0)) {
            eyes.addHeight(height);
        }
    }

    // above the seat of an upright rider, where Avatar.POSES puts a flat one higher. A pose the server sent changes the
    // height ahead of the seat
    void addSeated(PossibleEyes eyes, boolean mayBeFlat, boolean poseSent) {
        addTo(eyes, true, poseSent);
        for (int each = 0; mayBeFlat && each < scale.possibleCount(); each++) {
            double[] atScale = heights(scale.possible(each));
            double raised = raisedWhenFlat(scale.possible(each));
            for (int index = poseSent ? 0 : UPRIGHT_POSES; index < atScale.length; index++) {
                eyes.addHeight(raised + atScale[index]);
            }
        }
    }

    private double raisedWhenFlat(double scale) {
        ScaledPlayer scaled = new ScaledPlayer(scale);
        return seatHeight(Pose.STANDING, scaled) - seatHeight(Pose.SPIN_ATTACK, scaled);
    }

    private double seatHeight(Pose pose, ScaledPlayer scaled) {
        Vector3d attachment = data.vehicleAttachment(EntityType.PLAYER, pose, scaled, 0.0F);
        return attachment == null ? 0.0 : attachment.y();
    }

    public double minHeight() {
        double minHeight = Double.MAX_VALUE;
        for (int index = 0; index < possibleCount(); index++) {
            minHeight = Math.min(minHeight, possible(index));
        }
        return minHeight;
    }

    public EntityDimensions largestSize() {
        double largest = 0.0;
        for (int index = 0; index < scale.possibleCount(); index++) {
            largest = Math.max(largest, scale.possible(index));
        }
        return sizeOf(Pose.STANDING, new ScaledPlayer(largest));
    }

    private EntityDimensions sizeOf(Pose pose, ScaledPlayer scaled) {
        return Objects.requireNonNull(data.dimensions(EntityType.PLAYER, pose, scaled));
    }
}
