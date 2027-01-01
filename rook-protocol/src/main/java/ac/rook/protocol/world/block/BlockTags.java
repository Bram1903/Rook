/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.block;

import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.tag.TagKey;

public final class BlockTags {
    public static final TagKey<BlockType> BLOCKS_FLUID_FLOW = of("blocks_fluid_flow");
    public static final TagKey<BlockType> CAN_GLIDE_THROUGH = of("can_glide_through");
    public static final TagKey<BlockType> CAUSES_SUFFOCATION = of("causes_suffocation");
    public static final TagKey<BlockType> CLIMBABLE = of("climbable");
    public static final TagKey<BlockType> COMBINATION_STEP_SOUND_BLOCKS = of("combination_step_sound_blocks");
    public static final TagKey<BlockType> CRYSTAL_SOUND_BLOCKS = of("crystal_sound_blocks");
    public static final TagKey<BlockType> FALL_DAMAGE_RESETTING = of("fall_damage_resetting");
    public static final TagKey<BlockType> INSIDE_STEP_SOUND_BLOCKS = of("inside_step_sound_blocks");
    public static final TagKey<BlockType> SUPPRESSES_BOUNCE = of("suppresses_bounce");

    private BlockTags() {}

    private static TagKey<BlockType> of(String identifier) {
        return new TagKey<>(Identifier.parse(identifier));
    }
}
