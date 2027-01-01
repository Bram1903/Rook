/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.player.login;

import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.codec.EntityIdMapper;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;

import java.util.List;

public final class Login extends ClientboundPacket {
    private static final CommonPlayerSpawnInfoFields SPAWN = new CommonPlayerSpawnInfoFields();

    public Login(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        new SpawnInfoPacketCodecs().addTo(codecs);
    }

    public int entityId() {
        return values.intAt(LoginFields.ENTITY_ID);
    }

    public void entityId(int entityId) {
        values.set(LoginFields.ENTITY_ID, entityId);
    }

    public void levels(List<Dimension> levels) {
        values.set(LoginFields.LEVELS, List.copyOf(levels));
    }

    public int chunkRadius() {
        return values.intAt(LoginFields.CHUNK_RADIUS);
    }

    public boolean showDeathScreen() {
        return values.booleanAt(LoginFields.SHOW_DEATH_SCREEN);
    }

    public CommonPlayerSpawnInfo commonPlayerSpawnInfo() {
        return SPAWN.read(values);
    }

    public void commonPlayerSpawnInfo(CommonPlayerSpawnInfo commonPlayerSpawnInfo) {
        SPAWN.write(values, commonPlayerSpawnInfo);
    }

    @Override
    protected void mapIds(EntityIdMapper ids) {
        ids.map(LoginFields.ENTITY_ID);
    }
}
