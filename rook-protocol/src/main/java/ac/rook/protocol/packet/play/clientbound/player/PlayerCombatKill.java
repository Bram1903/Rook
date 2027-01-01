/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.player;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.codec.EntityIdMapper;
import ac.rook.protocol.release.Release;

public final class PlayerCombatKill extends ClientboundPacket {
    private static final IntField PLAYER_ID = new IntField(0);
    private static final ObjectField<Text> MESSAGE = new ObjectField<>(2);

    public PlayerCombatKill(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec playerId = PLAYER_ID.asVarInt();
        FieldCodecByProtocol message = MESSAGE.as(new TextCodecByProtocol());
        codecs.from(Release.V1_21_4, playerId, message);
    }

    public int playerId() {
        return values.intAt(PLAYER_ID);
    }

    @Override
    protected void mapIds(EntityIdMapper ids) {
        ids.map(PLAYER_ID);
    }
}
