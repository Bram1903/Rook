/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.lunar;

import ac.rook.core.player.client.mod.payload.ModPayloads;
import ac.rook.core.player.client.mod.payload.ModProtocol;
import ac.rook.core.player.client.mod.payload.PayloadChannel;
import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.registry.Identifier;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

// Lunar Client lists its mods on request and reports its inventory once a server turns that on. It sends its handshake
// once the server uses the channel. It reads the settings ahead of the request, so its response means they are on
public final class LunarChannel implements ModProtocol {
    public static final PayloadType<byte[]> CHANNEL = PayloadType.bytes(Identifier.parse("lunar:apollo"));

    private static final String JSON_CHANNEL = "apollo:json";
    private static final String HANDSHAKE = "lunarclient.apollo.player.v1.PlayerHandshakeMessage";
    private static final String INVENTORY_OPEN = "lunarclient.apollo.packetenrichment.v1.PlayerInventoryOpenMessage";
    private static final String INVENTORY_CLOSE = "lunarclient.apollo.packetenrichment.v1.PlayerInventoryCloseMessage";
    private static final String REQUEST = "lunarclient.apollo.modsetting.v1.InstalledModsRequest";
    private static final int REQUEST_ID = 1;

    private final UUID player;
    private final InventoryReports reports;
    private final Consumer<String> foundMod;
    private boolean announced;
    private boolean greeted;
    private boolean requested;
    private String requestId = "";
    private int requests;

    public LunarChannel(UUID player, InventoryReports reports, Consumer<String> foundMod) {
        this.player = player;
        this.reports = reports;
        this.foundMod = foundMod;
    }

    @Override
    public List<PayloadChannel<?>> channels() {
        return List.of(new PayloadChannel<>(CHANNEL, this::message));
    }

    @Override
    public void serverPayload(String channel, byte[] data) {
        boolean lunar = channel.equals(CHANNEL.channel().toString()) || channel.equals(JSON_CHANNEL);
        if (lunar && new String(data, StandardCharsets.ISO_8859_1).contains(LunarSettings.REPORTS)) {
            restart();
        }
    }

    @Override
    public void login() {
        announced = false;
    }

    @Override
    public void restart() {
        requested = false;
        reports.stop();
    }

    // announced once a login, as each may get another handshake, on which Apollo sends its settings again
    @Override
    public void update(ModPayloads payloads) {
        if (!announced && payloads.registered(CHANNEL)) {
            announced = true;
            payloads.send(PayloadType.REGISTER, List.of(CHANNEL.channel().toString()));
        }
        if (announced && greeted && !requested) {
            requested = true;
            payloads.send(CHANNEL, LunarSettings.message());
            // Apollo reads each as a UUID
            requestId = new UUID(player.getMostSignificantBits(), ++requests).toString();
            payloads.send(CHANNEL, ApolloMessage.write(REQUEST, new ProtobufWriter().text(REQUEST_ID, requestId)));
        }
    }

    private void message(byte[] payload) {
        try {
            ApolloMessage message = ApolloMessage.read(payload);
            switch (message.type()) {
                case HANDSHAKE -> greeted = true;
                case INVENTORY_OPEN -> reports.opened();
                case INVENTORY_CLOSE -> reports.closed();
                case InstalledMods.TYPE -> installed(InstalledMods.read(message.value()));
                default -> {}
            }
        } catch (IllegalArgumentException damaged) {
            // the client's own, and no other packet depends on it
        }
    }

    private void installed(InstalledMods mods) {
        if (requested && mods.requestId().equals(requestId)) {
            reports.start();
            mods.ids().forEach(foundMod);
        }
    }
}
