/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.player.login;

import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.composite.CompositeCodec;
import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.LongField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.position.BlockPositionCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.signed.ByteCodec;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.dimension.DimensionCodecByProtocol;
import ac.rook.protocol.world.dimension.DimensionType;
import ac.rook.protocol.world.dimension.DimensionTypeNumberCodecByProtocol;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import ac.rook.protocol.world.entity.player.mode.GameModeCodec;
import ac.rook.protocol.world.entity.player.mode.NotSetGameModeCodec;
import ac.rook.protocol.world.entity.player.mode.OptionalGameModeCodec;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;
import ac.rook.protocol.world.level.GlobalPosition;

public final class CommonPlayerSpawnInfoFields {
    public static final ObjectField<DimensionType> DIMENSION_TYPE = new ObjectField<>(0);
    public static final NullableField<Dimension> DIMENSION = new NullableField<>(2);
    public static final LongField SEED = new LongField(3);
    public static final ObjectField<GameMode> GAME_MODE = new ObjectField<>(4);
    public static final NullableField<GameMode> PREVIOUS_GAME_MODE = new NullableField<>(5);
    public static final BooleanField DEBUG = new BooleanField(6);
    public static final BooleanField FLAT = new BooleanField(7);
    public static final NullableField<GlobalPosition> LAST_DEATH_LOCATION = new NullableField<>(8);
    public static final IntField PORTAL_COOLDOWN = new IntField(9);
    public static final IntField SEA_LEVEL = new IntField(10);

    private static final DimensionCodecByProtocol DIMENSION_CODEC = new DimensionCodecByProtocol();
    private static final BlockPositionCodec BLOCK_POSITION = new BlockPositionCodec();

    public FieldCodecByProtocol dimensionTypeNumber(NumberCodec number) {
        return DIMENSION_TYPE.as(new DimensionTypeNumberCodecByProtocol(number));
    }

    public FieldCodecByProtocol dimensionTypeId() {
        return DIMENSION_TYPE.as(new RegistryEntryCodecByProtocol<>(Registries.DIMENSION_TYPE));
    }

    public FieldCodecByProtocol dimension() {
        return DIMENSION.as(DIMENSION_CODEC);
    }

    public FieldCodec seed() {
        return SEED.asLong();
    }

    public FieldCodec gameModeByte() {
        return GAME_MODE.as(new GameModeCodec(new ByteCodec()));
    }

    public FieldCodec gameModeVarInt() {
        return GAME_MODE.as(new GameModeCodec());
    }

    public FieldCodec previousGameModeByte() {
        return PREVIOUS_GAME_MODE.asNullable(new NotSetGameModeCodec(new ByteCodec()));
    }

    public FieldCodec previousGameModeOptional() {
        return PREVIOUS_GAME_MODE.asNullable(new OptionalGameModeCodec());
    }

    public FieldCodec debug() {
        return DEBUG.asBoolean();
    }

    public FieldCodec flat() {
        return FLAT.asBoolean();
    }

    public FieldCodecByProtocol lastDeathLocation() {
        CodecByProtocol<GlobalPosition> location = protocol -> new CompositeCodec<>(
                DIMENSION_CODEC.on(protocol),
                GlobalPosition::dimension,
                BLOCK_POSITION,
                GlobalPosition::position,
                GlobalPosition::new);
        return LAST_DEATH_LOCATION.asOptional(location);
    }

    public FieldCodec portalCooldown() {
        return PORTAL_COOLDOWN.asVarInt();
    }

    public FieldCodec seaLevel() {
        return SEA_LEVEL.asVarInt();
    }

    public CommonPlayerSpawnInfo read(FieldValues values) {
        return new CommonPlayerSpawnInfo(
                values.objectAt(DIMENSION_TYPE),
                values.nullableAt(DIMENSION),
                values.longAt(SEED),
                values.objectAt(GAME_MODE),
                values.nullableAt(PREVIOUS_GAME_MODE),
                values.booleanAt(DEBUG),
                values.booleanAt(FLAT),
                values.nullableAt(LAST_DEATH_LOCATION),
                values.intAt(PORTAL_COOLDOWN),
                values.intAt(SEA_LEVEL));
    }

    public void write(FieldValues values, CommonPlayerSpawnInfo info) {
        if (!values.created()) {
            requireParts(values, info);
        }
        values.set(DIMENSION_TYPE, info.dimensionType());
        values.set(DIMENSION, info.dimension());
        values.set(SEED, info.seed());
        values.set(GAME_MODE, info.gameMode());
        values.set(PREVIOUS_GAME_MODE, info.previousGameMode());
        values.set(DEBUG, info.debug());
        values.set(FLAT, info.flat());
        values.set(LAST_DEATH_LOCATION, info.lastDeathLocation());
        values.set(PORTAL_COOLDOWN, info.portalCooldown());
        values.set(SEA_LEVEL, info.seaLevel());
    }

    private static void requireParts(FieldValues values, CommonPlayerSpawnInfo info) {
        if (values.has(DIMENSION) && info.dimension() == null) {
            throw new IllegalArgumentException("Expected the dimension in this release");
        }
    }
}
