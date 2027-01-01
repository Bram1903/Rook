/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.event;

import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.signed.ByteCodec;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.codec.EntityIdMapper;
import ac.rook.protocol.packet.play.id.ConstantIds;
import ac.rook.protocol.packet.play.id.EntityEventIds;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

public final class EntityEvent extends ClientboundPacket {
    private static final IntField ENTITY_ID = new IntField(0);
    private static final NullableField<Type> EVENT = new NullableField<>(1);

    public EntityEvent(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        ConstantIds<Type> events = new EntityEventIds().ids();
        for (Release release : events.changes()) {
            codecs.from(release, ENTITY_ID.asInt(), EVENT.asNullable(events.codec(new ByteCodec(), release)));
        }
    }

    public int entityId() {
        return values.intAt(ENTITY_ID);
    }

    public void entityId(int entityId) {
        values.set(ENTITY_ID, entityId);
    }

    public @Nullable Type event() {
        return values.nullableAt(EVENT);
    }

    public void event(@Nullable Type event) {
        values.set(EVENT, event);
    }

    @Override
    protected void mapIds(EntityIdMapper ids) {
        ids.map(ENTITY_ID);
    }

    public static final class Type {
        public static final Type TIPPED_ARROW_PARTICLES = new Type("tipped_arrow_particles");
        public static final Type JUMP = new Type("jump");
        public static final Type KINETIC_HIT = new Type("kinetic_hit");
        public static final Type DEATH = new Type("death");
        public static final Type START_ATTACKING = new Type("start_attacking");
        public static final Type STOP_ATTACKING = new Type("stop_attacking");
        public static final Type TAMING_FAILED = new Type("taming_failed");
        public static final Type TAMING_SUCCEEDED = new Type("taming_succeeded");
        public static final Type SHAKE_WETNESS = new Type("shake_wetness");
        public static final Type USE_ITEM_COMPLETE = new Type("use_item_complete");
        public static final Type EAT_GRASS = new Type("eat_grass");
        public static final Type OFFER_FLOWER = new Type("offer_flower");
        public static final Type LOVE_HEARTS = new Type("love_hearts");
        public static final Type VILLAGER_ANGRY = new Type("villager_angry");
        public static final Type VILLAGER_HAPPY = new Type("villager_happy");
        public static final Type WITCH_HAT_MAGIC = new Type("witch_hat_magic");
        public static final Type ZOMBIE_CONVERTING = new Type("zombie_converting");
        public static final Type FIREWORKS_EXPLODE = new Type("fireworks_explode");
        public static final Type IN_LOVE_HEARTS = new Type("in_love_hearts");
        public static final Type SQUID_ANIM_SYNCH = new Type("squid_anim_synch");
        public static final Type SILVERFISH_MERGE_ANIM = new Type("silverfish_merge_anim");
        public static final Type GUARDIAN_ATTACK_SOUND = new Type("guardian_attack_sound");
        public static final Type REDUCED_DEBUG_INFO = new Type("reduced_debug_info");
        public static final Type FULL_DEBUG_INFO = new Type("full_debug_info");
        public static final Type PERMISSION_LEVEL_ALL = new Type("permission_level_all");
        public static final Type PERMISSION_LEVEL_MODERATORS = new Type("permission_level_moderators");
        public static final Type PERMISSION_LEVEL_GAMEMASTERS = new Type("permission_level_gamemasters");
        public static final Type PERMISSION_LEVEL_ADMINS = new Type("permission_level_admins");
        public static final Type PERMISSION_LEVEL_OWNERS = new Type("permission_level_owners");
        public static final Type ATTACK_BLOCKED = new Type("attack_blocked");
        public static final Type SHIELD_DISABLED = new Type("shield_disabled");
        public static final Type FISHING_ROD_REEL_IN = new Type("fishing_rod_reel_in");
        public static final Type ARMORSTAND_WOBBLE = new Type("armorstand_wobble");
        public static final Type STOP_OFFER_FLOWER = new Type("stop_offer_flower");
        public static final Type PROTECTED_FROM_DEATH = new Type("protected_from_death");
        public static final Type DOLPHIN_LOOKING_FOR_TREASURE = new Type("dolphin_looking_for_treasure");
        public static final Type RAVAGER_STUNNED = new Type("ravager_stunned");
        public static final Type TRUSTING_FAILED = new Type("trusting_failed");
        public static final Type TRUSTING_SUCCEEDED = new Type("trusting_succeeded");
        public static final Type VILLAGER_SWEAT = new Type("villager_sweat");
        public static final Type FOX_EAT = new Type("fox_eat");
        public static final Type TELEPORT = new Type("teleport");
        public static final Type MAINHAND_BREAK = new Type("mainhand_break");
        public static final Type OFFHAND_BREAK = new Type("offhand_break");
        public static final Type HEAD_BREAK = new Type("head_break");
        public static final Type CHEST_BREAK = new Type("chest_break");
        public static final Type LEGS_BREAK = new Type("legs_break");
        public static final Type FEET_BREAK = new Type("feet_break");
        public static final Type HONEY_SLIDE = new Type("honey_slide");
        public static final Type HONEY_JUMP = new Type("honey_jump");
        public static final Type SWAP_HANDS = new Type("swap_hands");
        public static final Type CANCEL_SHAKE_WETNESS = new Type("cancel_shake_wetness");
        public static final Type START_RAM = new Type("start_ram");
        public static final Type END_RAM = new Type("end_ram");
        public static final Type POOF = new Type("poof");
        public static final Type TENDRILS_SHIVER = new Type("tendrils_shiver");
        public static final Type SONIC_CHARGE = new Type("sonic_charge");
        public static final Type SNIFFER_DIGGING_SOUND = new Type("sniffer_digging_sound");
        public static final Type ARMADILLO_PEEK = new Type("armadillo_peek");
        public static final Type BODY_BREAK = new Type("body_break");
        public static final Type SHAKE = new Type("shake");
        public static final Type DROWN_PARTICLES = new Type("drown_particles");
        public static final Type SADDLE_BREAK = new Type("saddle_break");
        public static final Type RAVAGER_ROARED = new Type("ravager_roared");
        public static final Type TNT_PRIME = new Type("tnt_prime");
        public static final Type BOAT_SINK = new Type("boat_sink");
        public static final Type BOAT_LAUNCH = new Type("boat_launch");

        private final String name;

        private Type(String name) {
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }
}
