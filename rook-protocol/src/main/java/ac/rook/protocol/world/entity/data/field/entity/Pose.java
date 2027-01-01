/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.entity;

public final class Pose {
    public static final Pose STANDING = new Pose("standing");
    public static final Pose FALL_FLYING = new Pose("fall_flying");
    public static final Pose SLEEPING = new Pose("sleeping");
    public static final Pose SWIMMING = new Pose("swimming");
    public static final Pose SPIN_ATTACK = new Pose("spin_attack");
    public static final Pose CROUCHING = new Pose("crouching");
    public static final Pose LONG_JUMPING = new Pose("long_jumping");
    public static final Pose DYING = new Pose("dying");
    public static final Pose CROAKING = new Pose("croaking");
    public static final Pose USING_TONGUE = new Pose("using_tongue");
    public static final Pose SITTING = new Pose("sitting");
    public static final Pose ROARING = new Pose("roaring");
    public static final Pose SNIFFING = new Pose("sniffing");
    public static final Pose EMERGING = new Pose("emerging");
    public static final Pose DIGGING = new Pose("digging");
    public static final Pose SLIDING = new Pose("sliding");
    public static final Pose SHOOTING = new Pose("shooting");
    public static final Pose INHALING = new Pose("inhaling");

    private final String name;

    private Pose(String name) {
        this.name = name;
    }

    public String name() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }
}
