/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.login.clientbound;

import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.UuidCodec;
import ac.rook.protocol.network.connection.ConnectionOption;
import ac.rook.protocol.network.connection.ConnectionOptionsCodec;
import ac.rook.protocol.network.profile.GameProfile;
import ac.rook.protocol.network.profile.GameProfileCodec;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

import java.util.Set;
import java.util.UUID;

public final class LoginFinished extends ClientboundPacket {
    private static final ObjectField<GameProfile> PROFILE = new ObjectField<>(0);
    private static final NullableField<UUID> SESSION_ID = new NullableField<>(1);
    private static final NullableField<Set<ConnectionOption>> OPTIONS = new NullableField<>(2);

    public LoginFinished(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        UuidCodec uuid = new UuidCodec();
        FieldCodec profile = PROFILE.as(GameProfileCodec.withProperties(uuid, GameProfileCodec.propertiesFrom1205()));
        codecs.from(Release.V1_21_4, profile);
        codecs.from(Release.V26_2, profile, SESSION_ID.as(uuid));
        codecs.from(Release.V26_4, profile, SESSION_ID.as(uuid), OPTIONS.as(new ConnectionOptionsCodec()));
    }

    public GameProfile profile() {
        return values.objectAt(PROFILE);
    }

    public void profile(GameProfile profile) {
        values.set(PROFILE, profile);
    }

    public void sessionId(UUID sessionId) {
        values.set(SESSION_ID, sessionId);
    }

    public void options(Set<ConnectionOption> options) {
        values.set(OPTIONS, Set.copyOf(options));
    }
}
