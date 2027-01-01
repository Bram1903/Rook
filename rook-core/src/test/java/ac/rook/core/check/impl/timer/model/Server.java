/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.timer.model;

import ac.rook.core.PlaySession;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.dimension.DimensionType;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;

import java.util.List;
import java.util.Random;
import java.util.Set;

import static ac.rook.core.check.impl.timer.model.VanillaClientModel.MILLIS;
import static ac.rook.core.check.impl.timer.model.VanillaClientModel.SECOND;

// the server: it ticks at its own rate, frozen or not, with Rook's pings around each tick, and sends what changes the
// client's rate. Each packet goes to Rook first, then onto the link toward the model's client
final class Server {

    private final VanillaClientModel model;
    private final PlaySession session;
    private final Random random;
    private int pingsSeen;
    private float rate = 20.0F;
    private boolean frozen;
    private boolean externalPinger;
    private int externalPings;

    Server(VanillaClientModel model, PlaySession session, Random random) {
        this.model = model;
        this.session = session;
        this.random = random;
    }

    // another plugin pings inside each tick and after it, and Rook sends none of its own
    void externalPinger() {
        externalPinger = true;
    }

    void login() {
        session.advanceTo(model.now());
        session.join();
        model.link().toClient(model.now(), new ToClient.Level(Dimension.OVERWORLD, true));
    }

    void tick() {
        long now = model.now();
        session.advanceTo(now);
        session.serverTickStart();
        pings();
        long interval = (long) (SECOND / rate);
        model.at(now + Math.min(interval / 2, (long) (random.nextDouble() * 10 * MILLIS)), () -> {
            session.advanceTo(model.now());
            session.serverTickEnd();
            pings();
        });
        model.at(now + interval, this::tick);
    }

    void rate(float rate, boolean frozen) {
        this.rate = rate;
        this.frozen = frozen;
        tickingState();
    }

    void step(int steps) {
        session.advanceTo(model.now());
        session.sendToClient(Play.Clientbound.TICKING_STEP, step -> step.tickSteps(steps));
        model.link().toClient(model.now(), new ToClient.TickingStep(steps));
    }

    // PlayerList.respawn sends the respawn, then sendLevelInfo the server's ticking state again
    void respawn(Dimension dimension) {
        session.advanceTo(model.now());
        session.sendToClient(Play.Clientbound.RESPAWN, respawn -> {
            respawn.commonPlayerSpawnInfo(
                    CommonPlayerSpawnInfo.of(DimensionType.OVERWORLD).withDimension(dimension));
            respawn.dataToKeep(Set.of());
        });
        model.link().toClient(model.now(), new ToClient.Level(dimension, false));
        tickingState();
    }

    // the pings sent toward the client since the last, Rook's and another plugin's
    private void pings() {
        if (externalPinger) {
            session.externalPing(++externalPings);
        }
        List<Integer> pings = session.pings();
        for (; pingsSeen < pings.size(); pingsSeen++) {
            model.link().toClient(model.now(), new ToClient.Ping(pings.get(pingsSeen)));
        }
    }

    private void tickingState() {
        float sentRate = rate;
        boolean sentFrozen = frozen;
        session.advanceTo(model.now());
        session.sendToClient(Play.Clientbound.TICKING_STATE, state -> {
            state.tickRate(sentRate);
            state.frozen(sentFrozen);
        });
        model.link().toClient(model.now(), new ToClient.TickingState(sentRate, sentFrozen));
    }
}
