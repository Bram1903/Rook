/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core;

import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.mitigation.MitigationActions;
import ac.rook.core.mitigation.MitigationListener;
import ac.rook.core.mitigation.limit.reached.UnhandledPacket;
import ac.rook.core.packet.ClientboundDispatcher;
import ac.rook.core.packet.ConfigurationDispatcher;
import ac.rook.core.packet.ServerPositionDispatcher;
import ac.rook.core.packet.ServerboundDispatcher;
import ac.rook.core.player.PlayerServices;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.RookPlayerFactory;
import ac.rook.core.player.connection.transaction.id.PingIdSource;
import ac.rook.core.recording.Recording;
import ac.rook.core.world.chunk.SectionStores;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.user.attachment.Attachment;
import ac.rook.protocol.user.pipeline.Position;

import java.util.function.Function;

// the one way the anticheat is started, on a server, in a replay and in a test. It ends with the library plugin
public final class RookCore {

    // what the core leaves to whatever runs it
    public record Platform(
            Function<ProtocolUser, Recording> recordings,
            ViolationListener violations,
            MitigationListener mitigations,
            MitigationActions actions,
            PingIdSource pingIds) {

        public Platform(
                Function<ProtocolUser, Recording> recordings,
                ViolationListener violations,
                MitigationListener mitigations) {
            this(recordings, violations, mitigations, MitigationActions.none(), PingIdSource.standard());
        }

        public static Platform recording(Function<ProtocolUser, Recording> recordings) {
            return new Platform(recordings, ViolationListener.none(), MitigationListener.none());
        }
    }

    private RookCore() {}

    public static Attachment<RookPlayer> start(
            RookProtocol rookProtocol, CheckRegistry registry, ConfigHolder config, Platform platform) {
        return start(rookProtocol, registry, config, platform, new SectionStores());
    }

    public static Attachment<RookPlayer> start(
            RookProtocol rookProtocol,
            CheckRegistry registry,
            ConfigHolder config,
            Platform platform,
            SectionStores sectionStores) {
        PlayerServices services = new PlayerServices(
                rookProtocol,
                registry,
                config,
                platform.violations(),
                platform.mitigations(),
                platform.actions(),
                platform.pingIds());
        RookPlayerFactory factory = new RookPlayerFactory(platform.recordings(), services, sectionStores);
        Attachment<RookPlayer> players = rookProtocol.attachConcurrentAt(UserEvent.JOIN, factory);
        ListenerRegistry client = rookProtocol.events(Position.CLIENT);
        client.register(new ConfigurationDispatcher(factory.configured()));
        UnhandledPacket unhandled = new UnhandledPacket(players);
        client.onFailure(unhandled).register(new ServerboundDispatcher(players));
        client.register(new ClientboundDispatcher(players));
        rookProtocol.events(Position.SERVER).onFailure(unhandled).register(new ServerPositionDispatcher(players));
        return players;
    }

    // for a server, which has players of any release. Loaded only at its first player, a release would hold up
    // everybody on that event loop
    public static SectionStores loadReleases(RookProtocol rookProtocol) {
        SectionStores sectionStores = new SectionStores();
        Release.all().stream()
                .map(Release::protocol)
                .distinct()
                .filter(RookPlayerFactory::supports)
                .map(rookProtocol::prepare)
                .forEach(sectionStores::of);
        return sectionStores;
    }
}
