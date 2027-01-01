/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.marlow;

import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.mod.payload.ModPayloads;
import ac.rook.core.player.client.mod.payload.ModProtocol;
import ac.rook.core.player.client.mod.payload.PayloadChannel;
import ac.rook.protocol.network.payload.codec.PayloadCodec;
import ac.rook.protocol.network.payload.codec.PayloadReader;
import ac.rook.protocol.network.payload.codec.PayloadWriter;
import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.registry.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.List;

// Marlow's Crystal Optimizer: an outdated one is opted out, and a newer one has its hidden crystals followed once it
// returned the challenge
public final class MarlowOptimizer implements ModProtocol {

    private static final PayloadType<MarlowVersion> VERSION =
            PayloadType.of(Identifier.parse("marlowcrystal:version"), MarlowVersion.CODEC);
    private static final PayloadType<Integer> CHALLENGE =
            PayloadType.of(Identifier.parse("marlowcrystal:challenge"), new Challenge());
    private static final PayloadType<Integer> CHALLENGE_RESPONSE =
            PayloadType.of(Identifier.parse("marlowcrystal:challenge_response"), new Challenge());
    private static final PayloadType<byte[]> OPT_OUT = PayloadType.bytes(Identifier.parse("marlowcrystal:opt_out"));
    private static final PayloadType<byte[]> OPT_OUT_ACK =
            PayloadType.bytes(Identifier.parse("marlowcrystal:opt_out_ack"));

    private final RookPlayer player;
    private final ViolationListener listener;
    private @Nullable MarlowVersion version;
    private boolean challenged;
    private boolean optedOut;
    private boolean noticed;

    public MarlowOptimizer(RookPlayer player, ViolationListener listener) {
        this.player = player;
        this.listener = listener;
    }

    @Override
    public List<PayloadChannel<?>> channels() {
        return List.of(
                new PayloadChannel<>(VERSION, sent -> version = version == null ? sent : version),
                new PayloadChannel<>(CHALLENGE_RESPONSE, this::challengeResponse),
                new PayloadChannel<>(OPT_OUT_ACK, _ -> optOut()));
    }

    @Override
    public void update(ModPayloads payloads) {
        if (version != null && version.outdated() && !noticed) {
            noticed = true;
            listener.marlowOutdated(player);
        }
        if (version == null || challenged || optedOut) {
            return;
        }
        if (!version.outdated()) {
            challenged = true;
            payloads.send(CHALLENGE, challenge());
        } else if (payloads.registered(OPT_OUT)) {
            optedOut = true;
            payloads.send(OPT_OUT, EMPTY);
        }
    }

    private int challenge() {
        return player.user().uniqueId().hashCode();
    }

    private void challengeResponse(int response) {
        if (challenged && !optedOut && response == challenge()) {
            player.hiddenCrystals().start();
        }
    }

    // OptOutState lasts until the client disconnects, whoever opted it out
    private void optOut() {
        optedOut = true;
        player.hiddenCrystals().stop();
    }

    private static final class Challenge implements PayloadCodec<Integer> {

        @Override
        public Integer decode(PayloadReader in) {
            return in.readInt();
        }

        @Override
        public void encode(PayloadWriter out, Integer challenge) {
            out.writeInt(challenge);
        }
    }
}
