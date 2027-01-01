/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.packet;

import ac.rook.core.player.client.ConfiguredClient;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.event.ProtocolListeners;
import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.user.attachment.Attachment;

// a client has no player before it plays, so what it configures is kept for that player
public final class ConfigurationDispatcher implements ProtocolListeners {

    private final Attachment<ConfiguredClient> clients;

    public ConfigurationDispatcher(Attachment<ConfiguredClient> clients) {
        this.clients = clients;
    }

    @Override
    public void register(ListenerRegistry listeners) {
        listeners.listen(
                clients, Configuration.Serverbound.CUSTOM_PAYLOAD, (packet, client, _) -> client.customPayload(packet));
        // it may send some ahead of the login packet
        listeners.listen(clients, Play.Serverbound.CUSTOM_PAYLOAD, (packet, client, _) -> client.customPayload(packet));
        listeners.listen(
                clients,
                Configuration.Serverbound.CLIENT_INFORMATION,
                (packet, client, _) -> client.clientInformation(packet));
        listeners.listen(
                clients,
                Configuration.Serverbound.SELECT_KNOWN_PACKS,
                (_, client, context) -> client.knownPacks().response(context));
        listeners.after(
                clients,
                Configuration.Clientbound.SELECT_KNOWN_PACKS,
                (_, client, context) -> client.knownPacks().request(context));
        listeners.after(
                clients,
                Configuration.Clientbound.UPDATE_ENABLED_FEATURES,
                (packet, client, context) -> client.updateEnabledFeatures(packet, context));
    }
}
