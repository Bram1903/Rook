/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.id;

import ac.rook.protocol.packet.play.clientbound.entity.event.EntityEvent;
import ac.rook.protocol.release.Release;

public final class EntityEventIds {

    public ConstantIds<EntityEvent.Type> ids() {
        return new ConstantIds<EntityEvent.Type>()
                .add(EntityEvent.Type.TIPPED_ARROW_PARTICLES, 0, Release.V1_21_4)
                .add(EntityEvent.Type.JUMP, 1, Release.V1_21_4)
                .add(EntityEvent.Type.KINETIC_HIT, 2, Release.V1_21_11)
                .add(EntityEvent.Type.DEATH, 3, Release.V1_21_4)
                .add(EntityEvent.Type.START_ATTACKING, 4, Release.V1_21_4)
                .add(EntityEvent.Type.STOP_ATTACKING, 5, Release.V1_21_4)
                .add(EntityEvent.Type.TAMING_FAILED, 6, Release.V1_21_4)
                .add(EntityEvent.Type.TAMING_SUCCEEDED, 7, Release.V1_21_4)
                .add(EntityEvent.Type.SHAKE_WETNESS, 8, Release.V1_21_4)
                .add(EntityEvent.Type.USE_ITEM_COMPLETE, 9, Release.V1_21_4)
                .add(EntityEvent.Type.EAT_GRASS, 10, Release.V1_21_4)
                .add(EntityEvent.Type.OFFER_FLOWER, 11, Release.V1_21_4)
                .add(EntityEvent.Type.LOVE_HEARTS, 12, Release.V1_21_4)
                .add(EntityEvent.Type.VILLAGER_ANGRY, 13, Release.V1_21_4)
                .add(EntityEvent.Type.VILLAGER_HAPPY, 14, Release.V1_21_4)
                .add(EntityEvent.Type.WITCH_HAT_MAGIC, 15, Release.V1_21_4)
                .add(EntityEvent.Type.ZOMBIE_CONVERTING, 16, Release.V1_21_4)
                .add(EntityEvent.Type.FIREWORKS_EXPLODE, 17, Release.V1_21_4)
                .add(EntityEvent.Type.IN_LOVE_HEARTS, 18, Release.V1_21_4)
                .add(EntityEvent.Type.SQUID_ANIM_SYNCH, 19, Release.V1_21_4)
                .add(EntityEvent.Type.SILVERFISH_MERGE_ANIM, 20, Release.V1_21_4)
                .add(EntityEvent.Type.GUARDIAN_ATTACK_SOUND, 21, Release.V1_21_4)
                .add(EntityEvent.Type.REDUCED_DEBUG_INFO, 22, Release.V1_21_4)
                .add(EntityEvent.Type.FULL_DEBUG_INFO, 23, Release.V1_21_4)
                .add(EntityEvent.Type.PERMISSION_LEVEL_ALL, 24, Release.V1_21_4)
                .add(EntityEvent.Type.PERMISSION_LEVEL_MODERATORS, 25, Release.V1_21_4)
                .add(EntityEvent.Type.PERMISSION_LEVEL_GAMEMASTERS, 26, Release.V1_21_4)
                .add(EntityEvent.Type.PERMISSION_LEVEL_ADMINS, 27, Release.V1_21_4)
                .add(EntityEvent.Type.PERMISSION_LEVEL_OWNERS, 28, Release.V1_21_4)
                .add(EntityEvent.Type.ATTACK_BLOCKED, 29, Release.V1_21_4, Release.V1_21_4)
                .add(EntityEvent.Type.SHIELD_DISABLED, 30, Release.V1_21_4, Release.V1_21_4)
                .add(EntityEvent.Type.FISHING_ROD_REEL_IN, 31, Release.V1_21_4)
                .add(EntityEvent.Type.ARMORSTAND_WOBBLE, 32, Release.V1_21_4)
                .add(EntityEvent.Type.STOP_OFFER_FLOWER, 34, Release.V1_21_4)
                .add(EntityEvent.Type.PROTECTED_FROM_DEATH, 35, Release.V1_21_4)
                .add(EntityEvent.Type.DOLPHIN_LOOKING_FOR_TREASURE, 38, Release.V1_21_4)
                .add(EntityEvent.Type.RAVAGER_STUNNED, 39, Release.V1_21_4)
                .add(EntityEvent.Type.TRUSTING_FAILED, 40, Release.V1_21_4)
                .add(EntityEvent.Type.TRUSTING_SUCCEEDED, 41, Release.V1_21_4)
                .add(EntityEvent.Type.VILLAGER_SWEAT, 42, Release.V1_21_4)
                .add(EntityEvent.Type.FOX_EAT, 45, Release.V1_21_4)
                .add(EntityEvent.Type.TELEPORT, 46, Release.V1_21_4)
                .add(EntityEvent.Type.MAINHAND_BREAK, 47, Release.V1_21_4)
                .add(EntityEvent.Type.OFFHAND_BREAK, 48, Release.V1_21_4)
                .add(EntityEvent.Type.HEAD_BREAK, 49, Release.V1_21_4)
                .add(EntityEvent.Type.CHEST_BREAK, 50, Release.V1_21_4)
                .add(EntityEvent.Type.LEGS_BREAK, 51, Release.V1_21_4)
                .add(EntityEvent.Type.FEET_BREAK, 52, Release.V1_21_4)
                .add(EntityEvent.Type.HONEY_SLIDE, 53, Release.V1_21_4)
                .add(EntityEvent.Type.HONEY_JUMP, 54, Release.V1_21_4)
                .add(EntityEvent.Type.SWAP_HANDS, 55, Release.V1_21_4)
                .add(EntityEvent.Type.CANCEL_SHAKE_WETNESS, 56, Release.V1_21_4)
                .add(EntityEvent.Type.START_RAM, 58, Release.V1_21_4)
                .add(EntityEvent.Type.END_RAM, 59, Release.V1_21_4)
                .add(EntityEvent.Type.POOF, 60, Release.V1_21_4)
                .add(EntityEvent.Type.TENDRILS_SHIVER, 61, Release.V1_21_4)
                .add(EntityEvent.Type.SONIC_CHARGE, 62, Release.V1_21_4)
                .add(EntityEvent.Type.SNIFFER_DIGGING_SOUND, 63, Release.V1_21_4)
                .add(EntityEvent.Type.ARMADILLO_PEEK, 64, Release.V1_21_4)
                .add(EntityEvent.Type.BODY_BREAK, 65, Release.V1_21_4)
                .add(EntityEvent.Type.SHAKE, 66, Release.V1_21_4)
                .add(EntityEvent.Type.DROWN_PARTICLES, 67, Release.V1_21_5)
                .add(EntityEvent.Type.SADDLE_BREAK, 68, Release.V1_21_5)
                .add(EntityEvent.Type.RAVAGER_ROARED, 69, Release.V1_21_6)
                .add(EntityEvent.Type.TNT_PRIME, 70, Release.V26_2)
                .add(EntityEvent.Type.BOAT_SINK, 71, Release.V26_3)
                .add(EntityEvent.Type.BOAT_LAUNCH, 72, Release.V26_3);
    }
}
