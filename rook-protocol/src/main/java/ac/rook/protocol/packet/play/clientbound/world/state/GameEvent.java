/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.state;

import ac.rook.protocol.codec.constant.NullableConstantCodec;
import ac.rook.protocol.codec.field.FloatField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.unsigned.UnsignedByteCodec;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import ac.rook.protocol.world.entity.player.mode.GameModeIds;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class GameEvent extends ClientboundPacket {
    private static final NullableField<Type> EVENT = new NullableField<>(0);
    private static final FloatField PARAMETER = new FloatField(1);
    private static final List<Type> EVENTS = List.of(
            Type.NO_RESPAWN_BLOCK_AVAILABLE,
            Type.START_RAINING,
            Type.STOP_RAINING,
            Type.CHANGE_GAME_MODE,
            Type.WIN_GAME,
            Type.DEMO_EVENT,
            Type.PLAY_ARROW_HIT_SOUND,
            Type.RAIN_LEVEL_CHANGE,
            Type.THUNDER_LEVEL_CHANGE,
            Type.PUFFER_FISH_STING,
            Type.GUARDIAN_ELDER_EFFECT,
            Type.IMMEDIATE_RESPAWN,
            Type.LIMITED_CRAFTING,
            Type.LEVEL_CHUNKS_LOAD_START);

    public GameEvent(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(
                Release.V1_21_4,
                EVENT.asNullable(new NullableConstantCodec<>(new UnsignedByteCodec(), EVENTS)),
                PARAMETER.asFloat());
    }

    public @Nullable Type event() {
        return values.nullableAt(EVENT);
    }

    public void event(Type event) {
        values.set(EVENT, event);
    }

    public float parameter() {
        return values.floatAt(PARAMETER);
    }

    public void parameter(float parameter) {
        values.set(PARAMETER, parameter);
    }

    public @Nullable GameMode gameMode() {
        if (!Type.CHANGE_GAME_MODE.equals(event())) {
            return null;
        }
        return GameModeIds.byId((int) Math.floor(parameter() + 0.5F));
    }

    public void gameMode(GameMode gameMode) {
        parameter(GameModeIds.id(gameMode));
    }

    public static final class Type {
        public static final Type NO_RESPAWN_BLOCK_AVAILABLE = new Type("no_respawn_block_available");
        public static final Type START_RAINING = new Type("start_raining");
        public static final Type STOP_RAINING = new Type("stop_raining");
        public static final Type CHANGE_GAME_MODE = new Type("change_game_mode");
        public static final Type WIN_GAME = new Type("win_game");
        public static final Type DEMO_EVENT = new Type("demo_event");
        public static final Type PLAY_ARROW_HIT_SOUND = new Type("play_arrow_hit_sound");
        public static final Type RAIN_LEVEL_CHANGE = new Type("rain_level_change");
        public static final Type THUNDER_LEVEL_CHANGE = new Type("thunder_level_change");
        public static final Type PUFFER_FISH_STING = new Type("puffer_fish_sting");
        public static final Type GUARDIAN_ELDER_EFFECT = new Type("guardian_elder_effect");
        public static final Type IMMEDIATE_RESPAWN = new Type("immediate_respawn");
        public static final Type LIMITED_CRAFTING = new Type("limited_crafting");
        public static final Type LEVEL_CHUNKS_LOAD_START = new Type("level_chunks_load_start");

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
