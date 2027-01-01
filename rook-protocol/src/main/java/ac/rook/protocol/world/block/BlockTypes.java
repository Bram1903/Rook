/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.block;

import ac.rook.protocol.registry.Identifier;

interface BlockTypes {
    BlockType AIR = of("air");
    BlockType BAMBOO = of("bamboo");
    BlockType BAMBOO_SAPLING = of("bamboo_sapling");
    BlockType BEDROCK = of("bedrock");
    BlockType BIG_DRIPLEAF = of("big_dripleaf");
    BlockType BIG_DRIPLEAF_STEM = of("big_dripleaf_stem");
    BlockType BUBBLE_COLUMN = of("bubble_column");
    BlockType CACTUS = of("cactus");
    BlockType CAKE = of("cake");
    BlockType CAULDRON = of("cauldron");
    BlockType CAVE_AIR = of("cave_air");
    BlockType CAVE_VINES = of("cave_vines");
    BlockType CAVE_VINES_PLANT = of("cave_vines_plant");
    BlockType CHEST = of("chest");
    BlockType CHORUS_FLOWER = of("chorus_flower");
    BlockType COARSE_DIRT = of("coarse_dirt");
    BlockType COBBLESTONE = of("cobblestone");
    BlockType COBWEB = of("cobweb");
    BlockType COMPOSTER = of("composter");
    BlockType CRYING_OBSIDIAN = of("crying_obsidian");
    BlockType DIRT = of("dirt");
    BlockType DIRT_PATH = of("dirt_path");
    BlockType ENDER_CHEST = of("ender_chest");
    BlockType FARMLAND = of("farmland");
    BlockType FIRE = of("fire");
    BlockType FROGSPAWN = of("frogspawn");
    BlockType GLASS = of("glass");
    BlockType GLOW_LICHEN = of("glow_lichen");
    BlockType GRASS_BLOCK = of("grass_block");
    BlockType GRAVEL = of("gravel");
    BlockType HONEY_BLOCK = of("honey_block");
    BlockType HOPPER = of("hopper");
    BlockType ICE = of("ice");
    BlockType KELP = of("kelp");
    BlockType KELP_PLANT = of("kelp_plant");
    BlockType LADDER = of("ladder");
    BlockType LAVA = of("lava");
    BlockType LAVA_CAULDRON = of("lava_cauldron");
    BlockType LILY_PAD = of("lily_pad");
    BlockType MANGROVE_ROOTS = of("mangrove_roots");
    BlockType MOVING_PISTON = of("moving_piston");
    BlockType MUD = of("mud");
    BlockType MYCELIUM = of("mycelium");
    BlockType NETHER_PORTAL = of("nether_portal");
    BlockType NOTE_BLOCK = of("note_block");
    BlockType OAK_FENCE = of("oak_fence");
    BlockType OAK_LOG = of("oak_log");
    BlockType OAK_SLAB = of("oak_slab");
    BlockType OAK_STAIRS = of("oak_stairs");
    BlockType OAK_TRAPDOOR = of("oak_trapdoor");
    BlockType OBSIDIAN = of("obsidian");
    BlockType PISTON = of("piston");
    BlockType PISTON_HEAD = of("piston_head");
    BlockType PITCHER_CROP = of("pitcher_crop");
    BlockType PODZOL = of("podzol");
    BlockType POTENT_SULFUR = of("potent_sulfur");
    BlockType POWDER_SNOW = of("powder_snow");
    BlockType POWDER_SNOW_CAULDRON = of("powder_snow_cauldron");
    BlockType RED_BED = of("red_bed");
    BlockType RED_CARPET = of("red_carpet");
    BlockType RED_CONCRETE = of("red_concrete");
    BlockType RED_CONCRETE_POWDER = of("red_concrete_powder");
    BlockType REINFORCED_DEEPSLATE = of("reinforced_deepslate");
    BlockType RESIN_CLUMP = of("resin_clump");
    BlockType RESPAWN_ANCHOR = of("respawn_anchor");
    BlockType ROOTED_DIRT = of("rooted_dirt");
    BlockType SCAFFOLDING = of("scaffolding");
    BlockType SCULK_VEIN = of("sculk_vein");
    BlockType SHORT_GRASS = of("short_grass");
    BlockType SHULKER_BOX = of("shulker_box");
    BlockType SLIME_BLOCK = of("slime_block");
    BlockType SMOOTH_STONE_SLAB = of("smooth_stone_slab");
    BlockType SNOW = of("snow");
    BlockType SOUL_FIRE = of("soul_fire");
    BlockType SOUL_SAND = of("soul_sand");
    BlockType STICKY_PISTON = of("sticky_piston");
    BlockType STONE = of("stone");
    BlockType SWEET_BERRY_BUSH = of("sweet_berry_bush");
    BlockType TALL_GRASS = of("tall_grass");
    BlockType TNT = of("tnt");
    BlockType TORCH = of("torch");
    BlockType TRIPWIRE = of("tripwire");
    BlockType TRIPWIRE_HOOK = of("tripwire_hook");
    BlockType TWISTING_VINES = of("twisting_vines");
    BlockType TWISTING_VINES_PLANT = of("twisting_vines_plant");
    BlockType VOID_AIR = of("void_air");
    BlockType WATER = of("water");
    BlockType WATER_CAULDRON = of("water_cauldron");
    BlockType WEEPING_VINES = of("weeping_vines");
    BlockType WEEPING_VINES_PLANT = of("weeping_vines_plant");

    private static BlockType of(String identifier) {
        return new BlockType(Identifier.parse(identifier));
    }
}
