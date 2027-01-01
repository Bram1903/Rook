/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.session.client;

import ac.rook.core.config.mod.ListedMod;
import ac.rook.core.player.client.mod.lunar.InstalledMods;
import ac.rook.core.player.client.mod.lunar.LunarChannel;
import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.packet.PacketListeners;
import ac.rook.core.replay.world.session.RecordedSession;
import ac.rook.protocol.network.payload.BrandPayload;
import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.packet.common.serverbound.ServerboundCustomPayload;
import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.packet.play.Play;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class PayloadTracker {

    private final RecordedSession session;

    public PayloadTracker(RecordedSession session) {
        this.session = session;
    }

    public void listen(PacketListeners listeners) {
        listeners.listen(Configuration.Serverbound.CUSTOM_PAYLOAD, this::customPayload);
        listeners.listen(Play.Serverbound.CUSTOM_PAYLOAD, this::customPayload);
    }

    private void customPayload(ServerboundCustomPayload packet, PacketPlace place) {
        BrandPayload brand = payload(packet, PayloadType.BRAND);
        if (brand != null) {
            session.client(session.client().withBrand(brand.brand()));
            return;
        }
        byte[] lunar = payload(packet, LunarChannel.CHANNEL);
        if (lunar != null) {
            InstalledMods.read(lunar)
                    .ifPresent(mods -> session.client(session.client().withModIds(mods.ids())));
        }
        List<String> named = payload(packet, PayloadType.REGISTER);
        for (String channel : named != null ? named : List.of(packet.channel())) {
            session.client(session.client().withChannel(ListedMod.parseChannel(channel)));
        }
    }

    private static <P> @Nullable P payload(ServerboundCustomPayload packet, PayloadType<P> type) {
        try {
            return packet.payload(type);
        } catch (IllegalArgumentException damaged) {
            return null;
        }
    }
}
