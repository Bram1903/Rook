/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.effect;

import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.position.BlockPositionCodec;
import ac.rook.protocol.codec.number.signed.IntCodec;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.play.id.ConstantIds;
import ac.rook.protocol.packet.play.id.LevelEventIds;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

public final class LevelEvent extends ClientboundPacket {
    private static final NullableField<Type> EVENT = new NullableField<>(0);
    private static final ObjectField<BlockPosition> POSITION = new ObjectField<>(1);
    private static final IntField DATA = new IntField(2);
    private static final BooleanField GLOBAL_EVENT = new BooleanField(3);

    public LevelEvent(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodecByProtocol data = protocol ->
                new LevelEventDataFieldCodec(DATA.asInt(), protocol.registries().registry(Registries.JUKEBOX_SONG));
        ConstantIds<Type> events = new LevelEventIds().ids();
        for (Release release : events.changes()) {
            codecs.from(
                    release,
                    EVENT.asNullable(events.codec(new IntCodec(), release)),
                    POSITION.as(new BlockPositionCodec()),
                    data,
                    GLOBAL_EVENT.asBoolean());
        }
    }

    @Override
    public void writeInto(FieldValues written) {
        if (!values.created()
                && Type.SOUND_PLAY_JUKEBOX_SONG.equals(event())
                && values.fieldCodec(DATA) instanceof LevelEventDataFieldCodec from
                && written.fieldCodec(DATA) instanceof LevelEventDataFieldCodec to) {
            written.set(DATA, from.sentTo(to, data()));
        }
    }

    public @Nullable Type event() {
        return values.nullableAt(EVENT);
    }

    public BlockPosition position() {
        return values.objectAt(POSITION);
    }

    public int data() {
        return values.intAt(DATA);
    }

    public void event(Type event) {
        values.set(EVENT, event);
    }

    public void position(BlockPosition position) {
        values.set(POSITION, position);
    }

    public void data(int data) {
        values.set(DATA, data);
    }

    public void globalEvent(boolean globalEvent) {
        values.set(GLOBAL_EVENT, globalEvent);
    }

    public static final class Type {
        public static final Type SOUND_DISPENSER_DISPENSE = new Type("sound_dispenser_dispense");
        public static final Type SOUND_DISPENSER_FAIL = new Type("sound_dispenser_fail");
        public static final Type SOUND_DISPENSER_PROJECTILE_LAUNCH = new Type("sound_dispenser_projectile_launch");
        public static final Type SOUND_FIREWORK_SHOOT = new Type("sound_firework_shoot");
        public static final Type SOUND_EXTINGUISH_FIRE = new Type("sound_extinguish_fire");
        public static final Type SOUND_PLAY_JUKEBOX_SONG = new Type("sound_play_jukebox_song");
        public static final Type SOUND_STOP_JUKEBOX_SONG = new Type("sound_stop_jukebox_song");
        public static final Type SOUND_GHAST_WARNING = new Type("sound_ghast_warning");
        public static final Type SOUND_GHAST_FIREBALL = new Type("sound_ghast_fireball");
        public static final Type SOUND_DRAGON_FIREBALL = new Type("sound_dragon_fireball");
        public static final Type SOUND_BLAZE_FIREBALL = new Type("sound_blaze_fireball");
        public static final Type SOUND_ZOMBIE_WOODEN_DOOR = new Type("sound_zombie_wooden_door");
        public static final Type SOUND_ZOMBIE_IRON_DOOR = new Type("sound_zombie_iron_door");
        public static final Type SOUND_ZOMBIE_DOOR_CRASH = new Type("sound_zombie_door_crash");
        public static final Type SOUND_WITHER_BLOCK_BREAK = new Type("sound_wither_block_break");
        public static final Type SOUND_WITHER_BOSS_SPAWN = new Type("sound_wither_boss_spawn");
        public static final Type SOUND_WITHER_BOSS_SHOOT = new Type("sound_wither_boss_shoot");
        public static final Type SOUND_BAT_LIFTOFF = new Type("sound_bat_liftoff");
        public static final Type SOUND_ZOMBIE_INFECTED = new Type("sound_zombie_infected");
        public static final Type SOUND_ZOMBIE_CONVERTED = new Type("sound_zombie_converted");
        public static final Type SOUND_DRAGON_DEATH = new Type("sound_dragon_death");
        public static final Type SOUND_ANVIL_BROKEN = new Type("sound_anvil_broken");
        public static final Type SOUND_ANVIL_USED = new Type("sound_anvil_used");
        public static final Type SOUND_ANVIL_LAND = new Type("sound_anvil_land");
        public static final Type SOUND_PORTAL_TRAVEL = new Type("sound_portal_travel");
        public static final Type SOUND_CHORUS_GROW = new Type("sound_chorus_grow");
        public static final Type SOUND_CHORUS_DEATH = new Type("sound_chorus_death");
        public static final Type SOUND_BREWING_STAND_BREW = new Type("sound_brewing_stand_brew");
        public static final Type SOUND_END_PORTAL_SPAWN = new Type("sound_end_portal_spawn");
        public static final Type SOUND_PHANTOM_BITE = new Type("sound_phantom_bite");
        public static final Type SOUND_ZOMBIE_TO_DROWNED = new Type("sound_zombie_to_drowned");
        public static final Type SOUND_HUSK_TO_ZOMBIE = new Type("sound_husk_to_zombie");
        public static final Type SOUND_GRINDSTONE_USED = new Type("sound_grindstone_used");
        public static final Type SOUND_PAGE_TURN = new Type("sound_page_turn");
        public static final Type SOUND_SMITHING_TABLE_USED = new Type("sound_smithing_table_used");
        public static final Type SOUND_POINTED_DRIPSTONE_LAND = new Type("sound_pointed_dripstone_land");
        public static final Type SOUND_DRIP_LAVA_INTO_CAULDRON = new Type("sound_drip_lava_into_cauldron");
        public static final Type SOUND_DRIP_WATER_INTO_CAULDRON = new Type("sound_drip_water_into_cauldron");
        public static final Type SOUND_SKELETON_TO_STRAY = new Type("sound_skeleton_to_stray");
        public static final Type SOUND_CRAFTER_CRAFT = new Type("sound_crafter_craft");
        public static final Type SOUND_CRAFTER_FAIL = new Type("sound_crafter_fail");
        public static final Type SOUND_WIND_CHARGE_SHOOT = new Type("sound_wind_charge_shoot");
        public static final Type SOUND_SULFUR_SPIKE_LAND = new Type("sound_sulfur_spike_land");
        public static final Type SOUND_SPELL_POTION_SPLASH = new Type("sound_spell_potion_splash");
        public static final Type SOUND_INSTANT_POTION_SPLASH = new Type("sound_instant_potion_splash");
        public static final Type SOUND_ICICLE_LAND = new Type("sound_icicle_land");
        public static final Type SOUND_ZOMBIE_TO_FROSTBITE = new Type("sound_zombie_to_frostbite");
        public static final Type SOUND_FROSTBITE_TO_ZOMBIE = new Type("sound_frostbite_to_zombie");
        public static final Type SOUND_DROWNED_TO_ZOMBIE = new Type("sound_drowned_to_zombie");
        public static final Type COMPOSTER_FILL = new Type("composter_fill");
        public static final Type LAVA_FIZZ = new Type("lava_fizz");
        public static final Type REDSTONE_TORCH_BURNOUT = new Type("redstone_torch_burnout");
        public static final Type END_PORTAL_FRAME_FILL = new Type("end_portal_frame_fill");
        public static final Type DRIPSTONE_DRIP = new Type("dripstone_drip");
        public static final Type PARTICLES_AND_SOUND_PLANT_GROWTH = new Type("particles_and_sound_plant_growth");
        public static final Type PARTICLES_SHOOT_SMOKE = new Type("particles_shoot_smoke");
        public static final Type PARTICLES_AND_SOUND_DESTROY_BLOCK = new Type("particles_and_sound_destroy_block");
        public static final Type PARTICLES_SPELL_POTION_SPLASH = new Type("particles_spell_potion_splash");
        public static final Type PARTICLES_EYE_OF_ENDER_DEATH = new Type("particles_eye_of_ender_death");
        public static final Type PARTICLES_MOBBLOCK_SPAWN = new Type("particles_mobblock_spawn");
        public static final Type PARTICLES_DRAGON_FIREBALL_SPLASH = new Type("particles_dragon_fireball_splash");
        public static final Type PARTICLES_INSTANT_POTION_SPLASH = new Type("particles_instant_potion_splash");
        public static final Type PARTICLES_DRAGON_BLOCK_BREAK = new Type("particles_dragon_block_break");
        public static final Type PARTICLES_WATER_EVAPORATING = new Type("particles_water_evaporating");
        public static final Type PARTICLES_SHOOT_WHITE_SMOKE = new Type("particles_shoot_white_smoke");
        public static final Type PARTICLES_BEE_GROWTH = new Type("particles_bee_growth");
        public static final Type PARTICLES_TURTLE_EGG_PLACEMENT = new Type("particles_turtle_egg_placement");
        public static final Type PARTICLES_SMASH_ATTACK = new Type("particles_smash_attack");
        public static final Type PARTICLES_DESTROY_BLOCK = new Type("particles_destroy_block");
        public static final Type PARTICLES_DRAGON_EGG_TELEPORT = new Type("particles_dragon_egg_teleport");
        public static final Type PARTICLES_SHULKER_TELEPORT = new Type("particles_shulker_teleport");
        public static final Type PARTICLES_CONSUME_EFFECT_TELEPORT = new Type("particles_consume_effect_teleport");
        public static final Type PARTICLES_ENDERMAN_TELEPORT = new Type("particles_enderman_teleport");
        public static final Type PARTICLES_DESTROY_PROGRESS = new Type("particles_destroy_progress");
        public static final Type PARTICLES_AND_SOUND_DESTROY_PROGRESS =
                new Type("particles_and_sound_destroy_progress");
        public static final Type ANIMATION_END_GATEWAY_SPAWN = new Type("animation_end_gateway_spawn");
        public static final Type ANIMATION_DRAGON_SUMMON_ROAR = new Type("animation_dragon_summon_roar");
        public static final Type PARTICLES_ELECTRIC_SPARK = new Type("particles_electric_spark");
        public static final Type PARTICLES_WAX_ON = new Type("particles_wax_on");
        public static final Type PARTICLES_WAX_OFF = new Type("particles_wax_off");
        public static final Type PARTICLES_SCRAPE = new Type("particles_scrape");
        public static final Type PARTICLES_SCULK_CHARGE = new Type("particles_sculk_charge");
        public static final Type PARTICLES_SCULK_SHRIEK = new Type("particles_sculk_shriek");
        public static final Type PARTICLES_AND_SOUND_BRUSH_BLOCK_COMPLETE =
                new Type("particles_and_sound_brush_block_complete");
        public static final Type PARTICLES_EGG_CRACK = new Type("particles_egg_crack");
        public static final Type PARTICLES_TRIAL_SPAWNER_SPAWN = new Type("particles_trial_spawner_spawn");
        public static final Type PARTICLES_TRIAL_SPAWNER_SPAWN_MOB_AT =
                new Type("particles_trial_spawner_spawn_mob_at");
        public static final Type PARTICLES_TRIAL_SPAWNER_DETECT_PLAYER =
                new Type("particles_trial_spawner_detect_player");
        public static final Type ANIMATION_TRIAL_SPAWNER_EJECT_ITEM = new Type("animation_trial_spawner_eject_item");
        public static final Type ANIMATION_VAULT_ACTIVATE = new Type("animation_vault_activate");
        public static final Type ANIMATION_VAULT_DEACTIVATE = new Type("animation_vault_deactivate");
        public static final Type ANIMATION_VAULT_EJECT_ITEM = new Type("animation_vault_eject_item");
        public static final Type ANIMATION_SPAWN_COBWEB = new Type("animation_spawn_cobweb");
        public static final Type PARTICLES_TRIAL_SPAWNER_DETECT_PLAYER_OMINOUS =
                new Type("particles_trial_spawner_detect_player_ominous");
        public static final Type PARTICLES_TRIAL_SPAWNER_BECOME_OMINOUS =
                new Type("particles_trial_spawner_become_ominous");
        public static final Type PARTICLES_TRIAL_SPAWNER_SPAWN_ITEM = new Type("particles_trial_spawner_spawn_item");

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
