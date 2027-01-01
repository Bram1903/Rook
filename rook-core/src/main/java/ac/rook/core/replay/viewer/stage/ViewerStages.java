/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.stage;

import ac.rook.core.exemption.Exemption;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.replay.viewer.ReplayRequest;
import ac.rook.core.request.Ending;
import ac.rook.protocol.RookProtocol;
import lombok.Getter;

import java.util.concurrent.atomic.AtomicBoolean;

// the stage one viewer is in, on the thread of their connection
public final class ViewerStages {

    private static final ViewerStage ENDED = new ViewerStage() {};

    @Getter
    private final ViewerConnection connection;

    @Getter
    private final ReplayRequest request;

    private final Runnable ended;
    private final AtomicBoolean over = new AtomicBoolean();

    private boolean entered;

    @Getter
    private volatile ViewerStage current = new EnteringStage(this);

    public ViewerStages(ViewerConnection connection, ReplayRequest request, Runnable ended) {
        this.connection = connection;
        this.request = request;
        this.ended = ended;
    }

    public RookProtocol rookProtocol() {
        return connection.rookProtocol();
    }

    public RookPlayer player() {
        return connection.player();
    }

    public void start() {
        current.start();
    }

    public void end() {
        if (over.compareAndSet(false, true)) {
            if (entered) {
                Exemption exemption = request.exemption();
                player().exemptions()
                        .end(
                                exemption,
                                Ending.by(exemption.requester()),
                                rookProtocol().nanos());
            }
            finish();
        }
    }

    // on any thread, once their connection closed or Rook stops
    public void abandon() {
        if (over.compareAndSet(false, true)) {
            finish();
        }
    }

    public void next(ViewerStage stage) {
        current = stage;
        stage.start();
    }

    void enter() {
        long nanos = rookProtocol().nanos();
        entered = true;
        player().exemptions().start(request.exemption(), nanos);
        request.server().entered(nanos);
        next(new WatchingStage(this));
    }

    private void finish() {
        current = ENDED;
        request.replay().stop();
        ended.run();
        request.server().ended();
    }
}
