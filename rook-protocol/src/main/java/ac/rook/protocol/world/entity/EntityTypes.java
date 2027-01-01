/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity;

import ac.rook.protocol.registry.Identifier;

interface EntityTypes {
    EntityType ALLAY = of("allay");
    EntityType AREA_EFFECT_CLOUD = of("area_effect_cloud");
    EntityType ARMOR_STAND = of("armor_stand");
    EntityType ARROW = of("arrow");
    EntityType BAT = of("bat");
    EntityType BLOCK_DISPLAY = of("block_display");
    EntityType BREEZE_WIND_CHARGE = of("breeze_wind_charge");
    EntityType CAMEL = of("camel");
    EntityType CAMEL_HUSK = of("camel_husk");
    EntityType CAVE_SPIDER = of("cave_spider");
    EntityType COW = of("cow");
    EntityType CREEPER = of("creeper");
    EntityType DONKEY = of("donkey");
    EntityType DRAGON_FIREBALL = of("dragon_fireball");
    EntityType EGG = of("egg");
    EntityType ENDER_DRAGON = of("ender_dragon");
    EntityType ENDER_PEARL = of("ender_pearl");
    EntityType END_CRYSTAL = of("end_crystal");
    EntityType EVOKER_FANGS = of("evoker_fangs");
    EntityType EXPERIENCE_BOTTLE = of("experience_bottle");
    EntityType EXPERIENCE_ORB = of("experience_orb");
    EntityType EYE_OF_ENDER = of("eye_of_ender");
    EntityType FALLING_BLOCK = of("falling_block");
    EntityType FIREBALL = of("fireball");
    EntityType FIREWORK_ROCKET = of("firework_rocket");
    EntityType FISHING_BOBBER = of("fishing_bobber");
    EntityType GLOW_ITEM_FRAME = of("glow_item_frame");
    EntityType HAPPY_GHAST = of("happy_ghast");
    EntityType HORSE = of("horse");
    EntityType ICE_BALL = of("ice_ball");
    EntityType INTERACTION = of("interaction");
    EntityType ITEM = of("item");
    EntityType ITEM_DISPLAY = of("item_display");
    EntityType ITEM_FRAME = of("item_frame");
    EntityType LEASH_KNOT = of("leash_knot");
    EntityType LIGHTNING_BOLT = of("lightning_bolt");
    EntityType LINGERING_POTION = of("lingering_potion");
    EntityType LLAMA = of("llama");
    EntityType LLAMA_SPIT = of("llama_spit");
    EntityType MAGMA_CUBE = of("magma_cube");
    EntityType MARKER = of("marker");
    EntityType MINECART = of("minecart");
    EntityType MULE = of("mule");
    EntityType NAUTILUS = of("nautilus");
    EntityType OAK_BOAT = of("oak_boat");
    EntityType PAINTING = of("painting");
    EntityType PARROT = of("parrot");
    EntityType PHANTOM = of("phantom");
    EntityType PIG = of("pig");
    EntityType PLAYER = of("player");
    EntityType POLAR_BEAR = of("polar_bear");
    EntityType POTION = of("potion");
    EntityType PUFFERFISH = of("pufferfish");
    EntityType SALMON = of("salmon");
    EntityType SHULKER = of("shulker");
    EntityType SHULKER_BULLET = of("shulker_bullet");
    EntityType SKELETON_HORSE = of("skeleton_horse");
    EntityType SLIME = of("slime");
    EntityType SMALL_FIREBALL = of("small_fireball");
    EntityType SNIFFER = of("sniffer");
    EntityType SNOWBALL = of("snowball");
    EntityType SPECTRAL_ARROW = of("spectral_arrow");
    EntityType SPIDER = of("spider");
    EntityType SPLASH_POTION = of("splash_potion");
    EntityType STRIDER = of("strider");
    EntityType SULFUR_CUBE = of("sulfur_cube");
    EntityType TEXT_DISPLAY = of("text_display");
    EntityType TNT = of("tnt");
    EntityType TRADER_LLAMA = of("trader_llama");
    EntityType TRIDENT = of("trident");
    EntityType VEX = of("vex");
    EntityType VILLAGER = of("villager");
    EntityType WANDERING_TRADER = of("wandering_trader");
    EntityType WIND_CHARGE = of("wind_charge");
    EntityType WITHER_SKULL = of("wither_skull");
    EntityType ZOMBIE = of("zombie");
    EntityType ZOMBIE_HORSE = of("zombie_horse");
    EntityType ZOMBIE_NAUTILUS = of("zombie_nautilus");

    private static EntityType of(String identifier) {
        return new EntityType(Identifier.parse(identifier));
    }
}
