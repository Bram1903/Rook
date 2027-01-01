/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.id;

import ac.rook.protocol.packet.play.clientbound.world.effect.LevelEvent;
import ac.rook.protocol.release.Release;

public final class LevelEventIds {

    public ConstantIds<LevelEvent.Type> ids() {
        ConstantIds<LevelEvent.Type> ids = new ConstantIds<>();
        others(ids);
        return ids;
    }

    private static void others(ConstantIds<LevelEvent.Type> ids) {
        ids.add(LevelEvent.Type.SOUND_DISPENSER_DISPENSE, 1000, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_DISPENSER_FAIL, 1001, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_DISPENSER_PROJECTILE_LAUNCH, 1002, Release.V1_21_4, Release.V26_3)
                .add(LevelEvent.Type.SOUND_FIREWORK_SHOOT, 1004, Release.V1_21_4, Release.V26_3)
                .add(LevelEvent.Type.SOUND_EXTINGUISH_FIRE, 1009, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_PLAY_JUKEBOX_SONG, 1010, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_STOP_JUKEBOX_SONG, 1011, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_GHAST_WARNING, 1015, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_GHAST_FIREBALL, 1016, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_DRAGON_FIREBALL, 1017, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_BLAZE_FIREBALL, 1018, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_ZOMBIE_WOODEN_DOOR, 1019, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_ZOMBIE_IRON_DOOR, 1020, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_ZOMBIE_DOOR_CRASH, 1021, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_WITHER_BLOCK_BREAK, 1022, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_WITHER_BOSS_SPAWN, 1023, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_WITHER_BOSS_SHOOT, 1024, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_BAT_LIFTOFF, 1025, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_ZOMBIE_INFECTED, 1026, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_ZOMBIE_CONVERTED, 1027, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_DRAGON_DEATH, 1028, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_ANVIL_BROKEN, 1029, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_ANVIL_USED, 1030, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_ANVIL_LAND, 1031, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_PORTAL_TRAVEL, 1032, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_CHORUS_GROW, 1033, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_CHORUS_DEATH, 1034, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_BREWING_STAND_BREW, 1035, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_END_PORTAL_SPAWN, 1038, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_PHANTOM_BITE, 1039, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_ZOMBIE_TO_DROWNED, 1040, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_HUSK_TO_ZOMBIE, 1041, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_GRINDSTONE_USED, 1042, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_PAGE_TURN, 1043, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_SMITHING_TABLE_USED, 1044, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_POINTED_DRIPSTONE_LAND, 1045, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_DRIP_LAVA_INTO_CAULDRON, 1046, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_DRIP_WATER_INTO_CAULDRON, 1047, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_SKELETON_TO_STRAY, 1048, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_CRAFTER_CRAFT, 1049, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_CRAFTER_FAIL, 1050, Release.V1_21_4)
                .add(LevelEvent.Type.SOUND_WIND_CHARGE_SHOOT, 1051, Release.V1_21_4, Release.V26_3)
                .add(LevelEvent.Type.SOUND_SULFUR_SPIKE_LAND, 1052, Release.V26_2)
                .add(LevelEvent.Type.SOUND_SPELL_POTION_SPLASH, 1053, Release.V26_3)
                .add(LevelEvent.Type.SOUND_INSTANT_POTION_SPLASH, 1054, Release.V26_3)
                .add(LevelEvent.Type.SOUND_ICICLE_LAND, 1055, Release.V26_4)
                .add(LevelEvent.Type.SOUND_ZOMBIE_TO_FROSTBITE, 1056, Release.V26_4)
                .add(LevelEvent.Type.SOUND_FROSTBITE_TO_ZOMBIE, 1057, Release.V26_4)
                .add(LevelEvent.Type.SOUND_DROWNED_TO_ZOMBIE, 1058, Release.V26_4)
                .add(LevelEvent.Type.COMPOSTER_FILL, 1500, Release.V1_21_4)
                .add(LevelEvent.Type.LAVA_FIZZ, 1501, Release.V1_21_4)
                .add(LevelEvent.Type.REDSTONE_TORCH_BURNOUT, 1502, Release.V1_21_4)
                .add(LevelEvent.Type.END_PORTAL_FRAME_FILL, 1503, Release.V1_21_4)
                .add(LevelEvent.Type.DRIPSTONE_DRIP, 1504, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_AND_SOUND_PLANT_GROWTH, 1505, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_SHOOT_SMOKE, 2000, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_AND_SOUND_DESTROY_BLOCK, 2001, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_SPELL_POTION_SPLASH, 2002, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_EYE_OF_ENDER_DEATH, 2003, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_MOBBLOCK_SPAWN, 2004, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_DRAGON_FIREBALL_SPLASH, 2006, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_INSTANT_POTION_SPLASH, 2007, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_DRAGON_BLOCK_BREAK, 2008, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_WATER_EVAPORATING, 2009, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_SHOOT_WHITE_SMOKE, 2010, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_BEE_GROWTH, 2011, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_TURTLE_EGG_PLACEMENT, 2012, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_SMASH_ATTACK, 2013, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_DESTROY_BLOCK, 2014, Release.V26_3)
                .add(LevelEvent.Type.PARTICLES_DRAGON_EGG_TELEPORT, 2015, Release.V26_3)
                .add(LevelEvent.Type.PARTICLES_SHULKER_TELEPORT, 2016, Release.V26_3)
                .add(LevelEvent.Type.PARTICLES_CONSUME_EFFECT_TELEPORT, 2017, Release.V26_3)
                .add(LevelEvent.Type.PARTICLES_ENDERMAN_TELEPORT, 2018, Release.V26_3)
                .add(LevelEvent.Type.PARTICLES_DESTROY_PROGRESS, 2019, Release.V26_3)
                .add(LevelEvent.Type.PARTICLES_AND_SOUND_DESTROY_PROGRESS, 2020, Release.V26_3)
                .add(LevelEvent.Type.ANIMATION_END_GATEWAY_SPAWN, 3000, Release.V1_21_4)
                .add(LevelEvent.Type.ANIMATION_DRAGON_SUMMON_ROAR, 3001, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_ELECTRIC_SPARK, 3002, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_WAX_ON, 3003, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_WAX_OFF, 3004, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_SCRAPE, 3005, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_SCULK_CHARGE, 3006, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_SCULK_SHRIEK, 3007, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_AND_SOUND_BRUSH_BLOCK_COMPLETE, 3008, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_EGG_CRACK, 3009, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_TRIAL_SPAWNER_SPAWN, 3011, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_TRIAL_SPAWNER_SPAWN_MOB_AT, 3012, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_TRIAL_SPAWNER_DETECT_PLAYER, 3013, Release.V1_21_4)
                .add(LevelEvent.Type.ANIMATION_TRIAL_SPAWNER_EJECT_ITEM, 3014, Release.V1_21_4)
                .add(LevelEvent.Type.ANIMATION_VAULT_ACTIVATE, 3015, Release.V1_21_4)
                .add(LevelEvent.Type.ANIMATION_VAULT_DEACTIVATE, 3016, Release.V1_21_4)
                .add(LevelEvent.Type.ANIMATION_VAULT_EJECT_ITEM, 3017, Release.V1_21_4)
                .add(LevelEvent.Type.ANIMATION_SPAWN_COBWEB, 3018, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_TRIAL_SPAWNER_DETECT_PLAYER_OMINOUS, 3019, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_TRIAL_SPAWNER_BECOME_OMINOUS, 3020, Release.V1_21_4)
                .add(LevelEvent.Type.PARTICLES_TRIAL_SPAWNER_SPAWN_ITEM, 3021, Release.V1_21_4);
    }
}
