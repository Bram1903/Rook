/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.result.offset;

import lombok.Getter;

import java.util.function.Predicate;

public enum OffsetType {
    VELOCITY("Velocity", "Took less knockback than expected", OffsetDetails::reducedKnockback),
    PHASE("Phase", "Moved into a block", details -> details.enteredBlock() || details.continuesDeniedMove()),
    VEHICLE("Vehicle", "Made an impossible vehicle movement", OffsetDetails::inVehicle),
    JUMP_DELAY("JumpDelay", "Jumped again too soon", OffsetDetails::jumpedInDelay),
    GLIDE("Glide", "Made an impossible elytra movement", OffsetDetails::glided),
    FLUID("Fluid", "Made an impossible movement in water or lava", OffsetDetails::inFluid),
    STUCK("Stuck", "Ignored the slowdown of a block, such as a cobweb", OffsetDetails::stuck),
    NO_SLOW(
            "NoSlow",
            "Ignored the slowdown of an item, sneak or attack",
            details -> details.sideways() && details.slowed()),
    SPRINT("Sprint", "Sprinted when it is not possible", details -> details.sideways() && details.sprintedWrongly()),
    STEP("Step", "Stepped up too high", details -> details.upward() && details.stepped()),
    JUMP("Jump", "Made an impossible jump", details -> details.jumpedFromGround() || details.jumpedInAir()),
    FLY("Fly", "Made an impossible vertical movement", details -> !details.sideways()),
    SPEED("Speed", "Made an impossible horizontal movement", _ -> true);

    private static final OffsetType[] TYPES = values();

    @Getter
    private final String displayName;

    @Getter
    private final String description;

    private final Predicate<OffsetDetails> condition;

    OffsetType(String displayName, String description, Predicate<OffsetDetails> condition) {
        this.displayName = displayName;
        this.description = description;
        this.condition = condition;
    }

    static OffsetType of(OffsetDetails details) {
        for (OffsetType type : TYPES) {
            if (type.condition.test(details)) {
                return type;
            }
        }
        return SPEED;
    }
}
