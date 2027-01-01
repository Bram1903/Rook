/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.player.login;

import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.dimension.DimensionCodecByProtocol;

import java.util.List;

public final class SpawnInfoPacketCodecs {
    private static final CommonPlayerSpawnInfoFields SPAWN = new CommonPlayerSpawnInfoFields();

    public void addTo(CodecsByRelease codecs) {
        DimensionCodecByProtocol dimension = new DimensionCodecByProtocol();
        CodecByProtocol<List<Dimension>> levels = protocol -> new ListCodec<>(dimension.on(protocol));
        FieldCodec entityId = LoginFields.ENTITY_ID.asInt();
        FieldCodec hardcore = LoginFields.HARDCORE.asBoolean();
        FieldCodec maxPlayers = LoginFields.MAX_PLAYERS.asVarInt();
        FieldCodec chunkRadius = LoginFields.CHUNK_RADIUS.asVarInt();
        FieldCodec simulationDistance = LoginFields.SIMULATION_DISTANCE.asVarInt();
        FieldCodec reducedDebugInfo = LoginFields.REDUCED_DEBUG_INFO.asBoolean();
        FieldCodec showDeathScreen = LoginFields.SHOW_DEATH_SCREEN.asBoolean();
        FieldCodec doLimitedCrafting = LoginFields.DO_LIMITED_CRAFTING.asBoolean();
        FieldCodec onlineMode = LoginFields.ONLINE_MODE.asBoolean();
        FieldCodec enforcesSecureChat = LoginFields.ENFORCES_SECURE_CHAT.asBoolean();
        codecs.from(
                Release.V1_21_4,
                entityId,
                hardcore,
                LoginFields.LEVELS.as(levels),
                maxPlayers,
                chunkRadius,
                simulationDistance,
                reducedDebugInfo,
                showDeathScreen,
                doLimitedCrafting,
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
                enforcesSecureChat);
        codecs.from(
                Release.V26_2,
                entityId,
                hardcore,
                LoginFields.LEVELS.as(levels),
                maxPlayers,
                chunkRadius,
                simulationDistance,
                reducedDebugInfo,
                showDeathScreen,
                doLimitedCrafting,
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
                onlineMode,
                enforcesSecureChat);
        codecs.from(
                Release.V26_3,
                entityId,
                hardcore,
                LoginFields.LEVELS.as(levels),
                maxPlayers,
                chunkRadius,
                simulationDistance,
                reducedDebugInfo,
                showDeathScreen,
                doLimitedCrafting,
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
                onlineMode,
                enforcesSecureChat);
        codecs.from(
                Release.V26_4,
                entityId,
                hardcore,
                LoginFields.LEVELS.as(levels),
                maxPlayers,
                chunkRadius,
                simulationDistance,
                reducedDebugInfo,
                showDeathScreen,
                doLimitedCrafting,
                SPAWN.dimensionTypeId(),
                SPAWN.dimension(),
                SPAWN.gameModeVarInt(),
                SPAWN.previousGameModeOptional(),
                SPAWN.flat(),
                SPAWN.lastDeathLocation(),
                SPAWN.portalCooldown(),
                SPAWN.seaLevel(),
                onlineMode,
                enforcesSecureChat);
    }
}
