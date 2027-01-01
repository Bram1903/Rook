/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.level;

import ac.rook.core.replay.world.entity.RecordedEntities;
import ac.rook.core.replay.world.packet.LastPackets;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.definition.Definitions;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.dimension.DimensionType;
import ac.rook.protocol.world.dimension.DimensionTypeDefinition;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.Optional;

public final class RecordedLevel {

    @Getter
    private final LastPackets packets;

    @Getter
    private final RecordedChunks chunks;

    @Getter
    private final RecordedEntities entities;

    private @Nullable CommonPlayerSpawnInfo spawnInfo;

    public RecordedLevel() {
        this(new LastPackets(), new RecordedChunks(), new RecordedEntities());
    }

    private RecordedLevel(LastPackets packets, RecordedChunks chunks, RecordedEntities entities) {
        this.packets = packets;
        this.chunks = chunks;
        this.entities = entities;
    }

    public Optional<CommonPlayerSpawnInfo> spawnInfo() {
        return Optional.ofNullable(spawnInfo);
    }

    public @Nullable Dimension dimension() {
        return spawnInfo != null ? spawnInfo.dimension() : null;
    }

    public @Nullable DimensionTypeDefinition dimensionType(GameData data) {
        DimensionType type = spawnInfo != null ? spawnInfo.dimensionType() : null;
        return type != null
                ? data.registry(Registries.DIMENSION_TYPE).definition(type, Definitions.DIMENSION_TYPE)
                : null;
    }

    public long memory() {
        return packets.memory() + chunks.memory() + entities.memory();
    }

    public void enter(CommonPlayerSpawnInfo entered, int playerId) {
        packets.clear();
        chunks.clear();
        entities.retain(playerId);
        spawnInfo = entered;
    }

    public void leave() {
        packets.clear();
        chunks.clear();
        entities.clear();
        spawnInfo = null;
    }

    public RecordedLevel copy() {
        RecordedLevel copy = new RecordedLevel(packets.copy(), chunks.copy(), entities.copy());
        copy.spawnInfo = spawnInfo;
        return copy;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RecordedLevel level
                && Objects.equals(level.spawnInfo, spawnInfo)
                && level.packets.equals(packets)
                && level.chunks.equals(chunks)
                && level.entities.equals(entities);
    }

    @Override
    public int hashCode() {
        return Objects.hash(spawnInfo, packets, chunks, entities);
    }
}
