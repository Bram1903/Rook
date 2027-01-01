/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session;

import ac.rook.core.RookCore;
import ac.rook.core.TestConnection;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.core.recording.file.write.batch.BatchWriter;
import ac.rook.core.recording.save.ClosedRecording;
import ac.rook.core.recording.save.PluginSave;
import ac.rook.core.recording.writer.RecordingWriter;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.headless.HeadlessConnection;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.headless.direct.DirectOutput;
import ac.rook.protocol.headless.pipeline.PipelineConnection;
import ac.rook.protocol.headless.pipeline.PipelineOutput;
import ac.rook.protocol.network.connection.ClientIntent;
import ac.rook.protocol.network.profile.GameProfile;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.packet.handshake.Handshake;
import ac.rook.protocol.packet.login.Login;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.user.attachment.Attachment;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Logger;

public final class RecordedConnection {

    static final long OPENED = 5_000;
    static final EventType<String> FLAG = EventType.of("flag", Field.text("check", check -> check));
    private static final CheckRegistry STANDARD = CheckRegistry.standard();

    private final HeadlessProtocol platform = HeadlessProtocol.start(Logger.getLogger("RecordedConnection"));
    private final RookProtocol rook = platform.protocol();
    private final Path file;
    private final RecordingWriter writer;
    private final ClosingFiles files;
    private final Recordings recordings;
    private final Attachment<RookPlayer> players;
    private final HeadlessConnection connection;
    private final @Nullable PipelineConnection translated;
    private long nanos;

    public RecordedConnection(Path folder, Release release) {
        this(
                folder,
                release,
                new Codecs(Optional.empty()),
                new ConfigHolder(RookConfig.of(
                        STANDARD, Map.of("checks.max-flags", "0", "connection.disconnect-out-of-order", "false"))));
    }

    public RecordedConnection(Path folder, Release release, DirectOutput output) {
        this(
                folder,
                release,
                batches(new Codecs(Optional.empty())),
                new ConfigHolder(RookConfig.of(
                        STANDARD, Map.of("checks.max-flags", "0", "connection.disconnect-out-of-order", "false"))),
                output);
    }

    public RecordedConnection(Path folder, Release release, Codecs codecs, ConfigHolder config) {
        this(folder, release, batches(codecs), config);
    }

    public RecordedConnection(Path folder, Release release, BatchWriter batches, ConfigHolder config) {
        this(folder, release, batches, config, new IgnoredOutput());
    }

    private RecordedConnection(
            Path folder, Release release, BatchWriter batches, ConfigHolder config, DirectOutput output) {
        this.file = folder.resolve("session.rook");
        this.writer = RecordingWriter.start(batches);
        this.files = new ClosingFiles(file, OPENED);
        recordings = Recordings.register(rook, writer, files, config, STANDARD);
        players = RookCore.start(rook, STANDARD, config, RookCore.Platform.recording(recordings));
        connection = platform.connect(release, output);
        translated = null;
    }

    // a client behind a translator
    RecordedConnection(Path folder, Release server, Protocol client) {
        ConfigHolder config = new ConfigHolder(RookConfig.of(
                STANDARD, Map.of("checks.max-flags", "0", "connection.disconnect-out-of-order", "false")));
        this.file = folder.resolve("session.rook");
        this.writer = RecordingWriter.start(batches(new Codecs(Optional.empty())));
        this.files = new ClosingFiles(file, OPENED);
        recordings = Recordings.register(rook, writer, files, config, STANDARD);
        players = RookCore.start(rook, STANDARD, config, RookCore.Platform.recording(recordings));
        translated = platform.connect(server, client, new IgnoredPipelineOutput());
        connection = translated;
    }

    public Recordings recordings() {
        return recordings;
    }

    void pluginSaves(PluginSave save) {
        files.pluginSaves(save);
    }

    public List<ClosedRecording> closed() {
        return files.closed();
    }

    public RookProtocol rook() {
        return rook;
    }

    public Path file() {
        return file;
    }

    public void advanceTo(long nanos) {
        this.nanos = nanos;
    }

    public void handshake(Release release, String address, ClientIntent intent) {
        handshake(release.protocol(), address, intent);
    }

    private void handshake(Protocol client, String address, ClientIntent intent) {
        serverbound(Handshake.Serverbound.INTENTION, intention -> {
            intention.protocolVersion(client.number());
            intention.serverAddress(address);
            intention.serverPort(25565);
            intention.intention(intent);
        });
    }

    public void hello() {
        serverbound(Login.Serverbound.HELLO, hello -> {
            hello.name("Player");
            hello.profileId(TestConnection.PROFILE);
        });
    }

    public void intoPlay() {
        clientbound(Login.Clientbound.LOGIN_FINISHED, finished -> {
            finished.profile(GameProfile.of(TestConnection.PROFILE, "Player"));
            finished.sessionId(TestConnection.PROFILE);
            finished.options(Set.of());
        });
        serverbound(Login.Serverbound.LOGIN_ACKNOWLEDGED, _ -> {});
        clientbound(Configuration.Clientbound.FINISH_CONFIGURATION, _ -> {});
        serverbound(Configuration.Serverbound.FINISH_CONFIGURATION, _ -> {});
        clientbound(Play.Clientbound.LOGIN, TestConnection::join);
    }

    public void loginIntoPlay(Release release) {
        loginIntoPlay(release.protocol());
    }

    void loginIntoPlay(Protocol client) {
        handshake(client, "localhost", ClientIntent.LOGIN);
        hello();
        intoPlay();
    }

    void serverbound(byte[] packet) {
        connection.serverbound(packet, nanos);
    }

    public <P extends Packet> byte[] encoded(PacketType<P> type, Consumer<P> fields) {
        P packet = rook.packet(type);
        fields.accept(packet);
        return onThread(user -> rook.codec().encode(user, packet, Position.DEFAULT));
    }

    public <P extends Packet> void serverbound(PacketType<P> type, Consumer<P> fields) {
        P packet = rook.packet(type);
        fields.accept(packet);
        byte[] bytes = onThread(user -> rook.codec().encode(user, packet, Position.DEFAULT));
        if (translated != null) {
            translated.serverbound(Position.DEFAULT, bytes, nanos);
        } else {
            connection.serverbound(bytes, nanos);
        }
    }

    public <P extends Packet> void clientbound(PacketType<P> type, Consumer<P> fields) {
        P packet = rook.packet(type);
        fields.accept(packet);
        byte[] bytes = onThread(user -> rook.codec().encode(user, packet, Position.DEFAULT));
        if (translated != null) {
            translated.clientbound(Position.DEFAULT, bytes, nanos);
        } else {
            connection.clientbound(bytes, nanos);
        }
    }

    public @Nullable RookPlayer player() {
        return onThread(user -> {
            try {
                return user.require(players);
            } catch (IllegalStateException none) {
                return null;
            }
        });
    }

    void onSession(Consumer<RecordingSession> task) {
        recordings.execute(connection.user(), task);
    }

    void onPlayer(Consumer<RookPlayer> task) {
        onThread(user -> {
            task.accept(user.require(players));
            return true;
        });
    }

    public List<FileRecord> close() throws IOException {
        connection.close();
        writer.close();
        List<FileRecord> records = new ArrayList<>();
        if (Files.exists(file)) {
            new RecordingReader(new Codecs(Optional.empty())).read(file, records::add);
        }
        return records;
    }

    private static BatchWriter batches(Codecs codecs) {
        return new BatchWriter(codecs.writing(), codecs.fast());
    }

    private <T> T onThread(Function<ProtocolUser, T> task) {
        List<T> result = new ArrayList<>(1);
        rook.execute(connection.user(), () -> result.add(task.apply(connection.user())));
        if (result.isEmpty()) {
            throw new AssertionError("The task did not run on the user's thread");
        }
        return result.getFirst();
    }

    // as a check that flags at that time
    void flag(long nanos) {
        onPlayer(player -> player.recording().event(FLAG, "test", nanos));
    }

    private static final class IgnoredPipelineOutput implements PipelineOutput {

        @Override
        public void clientbound(Position position, byte[] packet) {}

        @Override
        public void serverbound(Position position, byte[] packet) {}

        @Override
        public void closed(Origin by, @Nullable String reason) {}
    }
}
