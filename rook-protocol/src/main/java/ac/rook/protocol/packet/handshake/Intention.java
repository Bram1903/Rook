/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.handshake;

import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.network.connection.ClientIntent;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

import java.util.List;

public final class Intention extends ServerboundPacket {
    private static final IntField PROTOCOL_VERSION = new IntField(0);
    private static final ObjectField<String> SERVER_ADDRESS = new ObjectField<>(1);
    private static final IntField SERVER_PORT = new IntField(2);
    private static final ObjectField<ClientIntent> INTENTION = new ObjectField<>(3);
    private static final int FIRST_INTENTION_ID = 1;

    public Intention(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec protocolVersion = PROTOCOL_VERSION.asVarInt();
        // Spigot and Paper read 32,767 where vanilla reads 255 or 1,024, as a proxy forwards a player's profile here
        FieldCodec serverAddress = SERVER_ADDRESS.as(new StringCodec());
        List<ClientIntent> withTransfer = List.of(ClientIntent.STATUS, ClientIntent.LOGIN, ClientIntent.TRANSFER);
        FieldCodec serverPort = SERVER_PORT.asUnsignedShort();

        codecs.from(Release.V1_21_4, protocolVersion, serverAddress, serverPort, intention(withTransfer));
    }

    private static FieldCodec intention(List<ClientIntent> intents) {
        return INTENTION.as(new ConstantCodec<>(new VarIntCodec(), FIRST_INTENTION_ID, OutOfBounds.REJECT, intents));
    }

    public void protocolVersion(int protocolVersion) {
        values.set(PROTOCOL_VERSION, protocolVersion);
    }

    public String serverAddress() {
        return values.objectAt(SERVER_ADDRESS);
    }

    public void serverAddress(String serverAddress) {
        values.set(SERVER_ADDRESS, serverAddress);
    }

    public void serverPort(int serverPort) {
        values.set(SERVER_PORT, serverPort);
    }

    public ClientIntent intention() {
        return values.objectAt(INTENTION);
    }

    public void intention(ClientIntent intention) {
        values.set(INTENTION, intention);
    }
}
