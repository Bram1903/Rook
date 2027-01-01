/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.state;

import ac.rook.protocol.connection.state.entity.UserEntityTypes;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.GameDataByProtocol;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.user.bedrock.BedrockLookup;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

public final class UserState {
    // Geyser gives a Bedrock player with no linked Java account a unique id whose upper half is zero
    private static final long BEDROCK_UPPER_HALF = 0L;

    private final GameDataByProtocol gameDataByProtocol;
    private final BedrockLookup bedrockLookup;
    // touched on the connection's thread alone
    private final UserEntityTypes entityTypes = new UserEntityTypes();
    private volatile @Nullable String name;
    private volatile @Nullable UUID uniqueId;
    private volatile Protocol protocol;
    private volatile GameData gameData;
    private volatile boolean bedrock;
    private volatile @Nullable String clientBrand;
    private volatile int entityId = -1;
    private volatile @Nullable Dimension dimension;
    private volatile boolean bundleOpen;
    private volatile boolean hadInfiniteMaterials;

    public UserState(GameDataByProtocol gameData, BedrockLookup bedrockLookup, Protocol protocol, boolean bedrock) {
        this.gameDataByProtocol = gameData;
        this.bedrockLookup = bedrockLookup;
        this.protocol = protocol;
        this.gameData = gameData.of(protocol);
        this.bedrock = bedrock;
    }

    public @Nullable String name() {
        return name;
    }

    public @Nullable UUID uniqueId() {
        return uniqueId;
    }

    public Protocol protocol() {
        return protocol;
    }

    public void clientProtocol(Protocol client) {
        if (client.supported()) {
            gameData = gameDataByProtocol.of(client);
        }
        protocol = client;
    }

    public GameData gameData() {
        return gameData;
    }

    public void clientGameData(GameData data) {
        gameData = data;
    }

    public void serverGameData(GameData data) {
        if (gameData.tables().protocol().equals(data.tables().protocol())) {
            gameData = data;
        }
    }

    public boolean bedrock() {
        return bedrock;
    }

    public @Nullable String clientBrand() {
        return clientBrand;
    }

    public int entityId() {
        return entityId;
    }

    public @Nullable Dimension dimension() {
        return dimension;
    }

    public boolean bundleOpen() {
        return bundleOpen;
    }

    public boolean hadInfiniteMaterials() {
        return hadInfiniteMaterials;
    }

    public UserEntityTypes entityTypes() {
        return entityTypes;
    }

    public void profile(String name, UUID uniqueId) {
        this.name = name;
        this.uniqueId = uniqueId;
        this.bedrock =
                bedrock || uniqueId.getMostSignificantBits() == BEDROCK_UPPER_HALF || bedrockLookup.bedrock(uniqueId);
    }

    public void clientBrand(String brand) {
        this.clientBrand = brand;
    }

    // vanilla's client makes a new level at a join, with the player's own entity in it
    public void joined(int entityId, @Nullable Dimension dimension) {
        this.entityId = entityId;
        this.dimension = dimension;
        entityTypes.clear();
        entityTypes.put(entityId, EntityType.PLAYER);
    }

    // vanilla's client gives the new player the id of the old one, in the level it keeps or makes
    public void respawned(@Nullable Dimension dimension, boolean replacesLevel) {
        this.dimension = dimension;
        if (replacesLevel) {
            entityTypes.clear();
        }
        entityTypes.put(entityId, EntityType.PLAYER);
    }

    // only the connection's thread writes it
    public void toggleBundle() {
        bundleOpen = !bundleOpen;
    }

    public void infiniteMaterials() {
        hadInfiniteMaterials = true;
    }
}
