/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.inventory.screen;

import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.item.trading.MerchantOffer;
import ac.rook.protocol.world.item.trading.MerchantOfferCodec;

import java.util.List;

public final class MerchantOffers extends ClientboundPacket {
    private static final IntField CONTAINER_ID = new IntField(0);
    private static final ObjectField<List<MerchantOffer>> OFFERS = new ObjectField<>(1);
    private static final IntField VILLAGER_LEVEL = new IntField(2);
    private static final IntField VILLAGER_XP = new IntField(3);
    private static final BooleanField SHOW_PROGRESS = new BooleanField(4);
    private static final BooleanField CAN_RESTOCK = new BooleanField(5);

    public MerchantOffers(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        CodecByProtocol<MerchantOffer> offer = MerchantOfferCodec.byProtocol();
        FieldCodecByProtocol offers = OFFERS.as(protocol -> new ListCodec<>(offer.on(protocol)));
        FieldCodec level = VILLAGER_LEVEL.asVarInt();
        FieldCodec xp = VILLAGER_XP.asVarInt();
        codecs.from(
                Release.V1_21_4,
                CONTAINER_ID.asVarInt(),
                offers,
                level,
                xp,
                SHOW_PROGRESS.asBoolean(),
                CAN_RESTOCK.asBoolean());
    }

    public int containerId() {
        return values.intAt(CONTAINER_ID);
    }

    public void containerId(int containerId) {
        values.set(CONTAINER_ID, containerId);
    }

    public List<MerchantOffer> offers() {
        return values.objectAt(OFFERS);
    }

    public void offers(List<MerchantOffer> offers) {
        values.set(OFFERS, List.copyOf(offers));
    }
}
