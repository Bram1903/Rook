/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item;

import ac.rook.protocol.registry.Identifier;

interface ItemTypes {
    ItemType AIR = of("air");
    ItemType APPLE = of("apple");
    ItemType ARROW = of("arrow");
    ItemType BARRIER = of("barrier");
    ItemType BLUE_EGG = of("blue_egg");
    ItemType BOOK = of("book");
    ItemType BOW = of("bow");
    ItemType BOWL = of("bowl");
    ItemType BRICK = of("brick");
    ItemType BROWN_EGG = of("brown_egg");
    ItemType BRUSH = of("brush");
    ItemType BUCKET = of("bucket");
    ItemType CARROT_ON_A_STICK = of("carrot_on_a_stick");
    ItemType CLOCK = of("clock");
    ItemType COMPARATOR = of("comparator");
    ItemType CROSSBOW = of("crossbow");
    ItemType DEBUG_STICK = of("debug_stick");
    ItemType DIAMOND_SHOVEL = of("diamond_shovel");
    ItemType DIAMOND_SWORD = of("diamond_sword");
    ItemType DIRT = of("dirt");
    ItemType DRAGON_BREATH = of("dragon_breath");
    ItemType EGG = of("egg");
    ItemType ELYTRA = of("elytra");
    ItemType EMERALD = of("emerald");
    ItemType ENDER_EYE = of("ender_eye");
    ItemType ENDER_PEARL = of("ender_pearl");
    ItemType END_CRYSTAL = of("end_crystal");
    ItemType EXPERIENCE_BOTTLE = of("experience_bottle");
    ItemType FIRE_CHARGE = of("fire_charge");
    ItemType FLINT_AND_STEEL = of("flint_and_steel");
    ItemType FROGSPAWN = of("frogspawn");
    ItemType GLASS_BOTTLE = of("glass_bottle");
    ItemType GLOWSTONE = of("glowstone");
    ItemType GOAT_HORN = of("goat_horn");
    ItemType GOLDEN_APPLE = of("golden_apple");
    ItemType GOLDEN_SWORD = of("golden_sword");
    ItemType GRAY_STAINED_GLASS_PANE = of("gray_stained_glass_pane");
    ItemType HONEY_BOTTLE = of("honey_bottle");
    ItemType IRON_SPEAR = of("iron_spear");
    ItemType IRON_SWORD = of("iron_sword");
    ItemType LAVA_BUCKET = of("lava_bucket");
    ItemType LEATHER_BOOTS = of("leather_boots");
    ItemType LILY_PAD = of("lily_pad");
    ItemType LIME_DYE = of("lime_dye");
    ItemType LINGERING_POTION = of("lingering_potion");
    ItemType MILK_BUCKET = of("milk_bucket");
    ItemType NETHERITE_SWORD = of("netherite_sword");
    ItemType POTENT_SULFUR = of("potent_sulfur");
    ItemType POWDER_SNOW_BUCKET = of("powder_snow_bucket");
    ItemType RED_BUNDLE = of("red_bundle");
    ItemType RED_DYE = of("red_dye");
    ItemType RESPAWN_ANCHOR = of("respawn_anchor");
    ItemType SADDLE = of("saddle");
    ItemType SHIELD = of("shield");
    ItemType SNOWBALL = of("snowball");
    ItemType SPECTRAL_ARROW = of("spectral_arrow");
    ItemType SPLASH_POTION = of("splash_potion");
    ItemType SPYGLASS = of("spyglass");
    ItemType STICK = of("stick");
    ItemType STONE = of("stone");
    ItemType STONE_SWORD = of("stone_sword");
    ItemType TRIDENT = of("trident");
    ItemType TRIPWIRE_HOOK = of("tripwire_hook");
    ItemType WARPED_FUNGUS_ON_A_STICK = of("warped_fungus_on_a_stick");
    ItemType WATER_BUCKET = of("water_bucket");
    ItemType WHITE_HARNESS = of("white_harness");
    ItemType WIND_CHARGE = of("wind_charge");
    ItemType WOODEN_SWORD = of("wooden_sword");
    ItemType WRITABLE_BOOK = of("writable_book");

    private static ItemType of(String identifier) {
        return new ItemType(Identifier.parse(identifier));
    }
}
