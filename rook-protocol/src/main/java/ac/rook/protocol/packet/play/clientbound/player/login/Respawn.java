/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.player.login;

import ac.rook.protocol.codec.constant.ConstantSetCodec;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.signed.ByteCodec;
import ac.rook.protocol.codec.number.signed.IntCodec;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;

import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class Respawn extends ClientboundPacket {
    private static final ObjectField<Set<DataToKeep>> DATA_TO_KEEP = new ObjectField<>(11);
    private static final CommonPlayerSpawnInfoFields SPAWN = new CommonPlayerSpawnInfoFields();

    public Respawn(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec dataToKeep = DATA_TO_KEEP.as(new ConstantSetCodec<>(
                new ByteCodec(), List.of(DataToKeep.KEEP_ATTRIBUTE_MODIFIERS, DataToKeep.KEEP_ENTITY_DATA)));
        FieldCodecByProtocol dimensionTypeNumber = SPAWN.dimensionTypeNumber(new IntCodec());

        codecs.from(
                Release.V1_21_4,
                SPAWN.dimensionTypeId(),
                SPAWN.dimension(),
                SPAWN.seed(),
                SPAWN.gameModeByte(),
                SPAWN.previousGameModeByte(),
                SPAWN.debug(),
                SPAWN.flat(),
                SPAWN.lastDeathLocation(),
                SPAWN.portalCooldown(),
                SPAWN.seaLevel(),
                dataToKeep);
        codecs.from(
                Release.V26_3,
                SPAWN.dimensionTypeId(),
                SPAWN.dimension(),
                SPAWN.seed(),
                SPAWN.gameModeVarInt(),
                SPAWN.previousGameModeOptional(),
                SPAWN.debug(),
                SPAWN.flat(),
                SPAWN.lastDeathLocation(),
                SPAWN.portalCooldown(),
                SPAWN.seaLevel(),
                dataToKeep);
        codecs.from(
                Release.V26_4,
                SPAWN.dimensionTypeId(),
                SPAWN.dimension(),
                SPAWN.gameModeVarInt(),
                SPAWN.previousGameModeOptional(),
                SPAWN.flat(),
                SPAWN.lastDeathLocation(),
                SPAWN.portalCooldown(),
                SPAWN.seaLevel(),
                dataToKeep);
    }

    public CommonPlayerSpawnInfo commonPlayerSpawnInfo() {
        return SPAWN.read(values);
    }

    public void commonPlayerSpawnInfo(CommonPlayerSpawnInfo commonPlayerSpawnInfo) {
        SPAWN.write(values, commonPlayerSpawnInfo);
    }

    public Set<DataToKeep> dataToKeep() {
        return values.objectAt(DATA_TO_KEEP);
    }

    public void dataToKeep(Set<DataToKeep> dataToKeep) {
        values.set(DATA_TO_KEEP, Set.copyOf(dataToKeep));
    }

    public enum DataToKeep {
        KEEP_ATTRIBUTE_MODIFIERS,
        KEEP_ENTITY_DATA;

        @Override
        public String toString() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
