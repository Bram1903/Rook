/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.headless;

import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.headless.direct.DirectConnection;
import ac.rook.protocol.headless.direct.DirectOutput;
import ac.rook.protocol.headless.direct.DirectTransport;
import ac.rook.protocol.headless.pipeline.PipelineConnection;
import ac.rook.protocol.headless.pipeline.PipelineOutput;
import ac.rook.protocol.headless.pipeline.PipelineTransport;
import ac.rook.protocol.log.ProtocolLog;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.GameDataByProtocol;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Protocols;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.Executor;
import java.util.logging.Logger;

public final class HeadlessProtocol {
    private final HeadlessTime time = new HeadlessTime();
    private final Executor thread = Runnable::run;
    private final RookProtocol protocol;

    private HeadlessProtocol(Logger logger) {
        this.protocol = RookProtocol.load(logger, time);
    }

    public static HeadlessProtocol start(Logger logger) {
        return new HeadlessProtocol(logger);
    }

    public static GameData data(Release release) {
        return Data.BY_PROTOCOL.of(release.protocol());
    }

    public RookProtocol protocol() {
        return protocol;
    }

    public DirectConnection connect(Release release, DirectOutput output) {
        DirectTransport transport = new DirectTransport(output, thread);
        return new DirectConnection(protocol.connections().connect(release, transport), transport, time);
    }

    public PipelineConnection connect(Release server, @Nullable Protocol client, PipelineOutput output) {
        PipelineTransport transport = new PipelineTransport(output, thread, client);
        return new PipelineConnection(protocol.connections().connect(server, transport), transport, time);
    }

    public void advanceTo(long nanos) {
        time.advanceTo(nanos);
    }

    private static final class Data {
        private static final GameDataByProtocol BY_PROTOCOL = new GameDataByProtocol(
                Protocols.load(HeadlessProtocol.class.getClassLoader()),
                ProtocolLog.of(Logger.getLogger("Rook")).definitions());
    }
}
