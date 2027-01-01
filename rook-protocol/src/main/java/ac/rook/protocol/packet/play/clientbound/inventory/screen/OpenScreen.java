/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.inventory.screen;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.inventory.MenuType;
import org.jspecify.annotations.Nullable;

public final class OpenScreen extends ClientboundPacket {
    private static final IntField CONTAINER_ID = new IntField(0);
    private static final NullableField<MenuType> MENU_TYPE = new NullableField<>(1);
    private static final ObjectField<Text> TITLE = new ObjectField<>(2);

    public OpenScreen(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        TextCodecByProtocol text = new TextCodecByProtocol();
        FieldCodec containerId = CONTAINER_ID.asVarInt();
        FieldCodecByProtocol title = TITLE.as(text);
        FieldCodecByProtocol menuType = MENU_TYPE.as(new RegistryEntryCodecByProtocol<>(Registries.MENU));
        codecs.from(Release.V1_21_4, containerId, menuType, title);
    }

    public int containerId() {
        return values.intAt(CONTAINER_ID);
    }

    public void containerId(int containerId) {
        values.set(CONTAINER_ID, containerId);
    }

    public @Nullable MenuType menuType() {
        return values.nullableAt(MENU_TYPE);
    }

    public void menuType(MenuType menuType) {
        values.set(MENU_TYPE, menuType);
    }

    public void title(Text title) {
        values.set(TITLE, title);
    }
}
