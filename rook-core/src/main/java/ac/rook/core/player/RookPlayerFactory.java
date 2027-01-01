/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player;

import ac.rook.core.player.client.ConfiguredClient;
import ac.rook.core.recording.Recording;
import ac.rook.core.world.chunk.SectionStores;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.user.attachment.Attachment;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;

public final class RookPlayerFactory implements Function<ProtocolUser, @Nullable RookPlayer> {

    private final Function<ProtocolUser, Recording> recordings;
    private final PlayerServices services;

    @Getter
    private final Attachment<ConfiguredClient> configured;

    private final SectionStores sectionStores;

    public RookPlayerFactory(
            Function<ProtocolUser, Recording> recordings, PlayerServices services, SectionStores sectionStores) {
        this.recordings = recordings;
        this.services = services;
        this.sectionStores = sectionStores;
        this.configured = services.rookProtocol().attach(_ -> new ConfiguredClient());
    }

    public static boolean supports(Protocol protocol) {
        return protocol.supported() && protocol.isAtLeast(Release.V1_21_4);
    }

    @Override
    public @Nullable RookPlayer apply(ProtocolUser user) {
        if (user.bedrock() || !supports(user.protocol())) {
            return null;
        }
        RookPlayer player = new RookPlayer(user, recordings.apply(user), sectionStores.of(user.data()), services);
        ConfiguredClient client = user.get(configured);
        if (client != null) {
            client.applyTo(player, services.rookProtocol());
        }
        return player;
    }
}
