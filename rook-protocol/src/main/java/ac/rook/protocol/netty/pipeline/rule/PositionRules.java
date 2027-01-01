/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.pipeline.rule;

import ac.rook.protocol.netty.pipeline.HandlerNames;
import ac.rook.protocol.netty.transport.ViaVersionClient;
import ac.rook.protocol.user.pipeline.Position;

import java.util.ArrayList;
import java.util.List;

// names read in ViaVersion 5.12.3 and PacketEvents 2.15.0
public final class PositionRules {
    // read in vanilla 26.4, the handlers that frame, encrypt and compress
    private static final List<String> INBOUND_FRAME = List.of("decrypt", "splitter", "decompress");
    private static final List<String> OUTBOUND_FRAME = List.of("encrypt", "prepender", "compress");

    private final FlowRules atDefault;
    private final FlowRules atServer;
    private final FlowRules atClient;

    public PositionRules() {
        List<String> inboundOuter = with(INBOUND_FRAME, ViaVersionClient.DECODER);
        List<String> outboundOuter = with(OUTBOUND_FRAME, ViaVersionClient.ENCODER);

        this.atDefault = new FlowRules(
                new PositionRule(
                        HandlerNames.DECODER, inboundOuter, List.of("pe-decoder-", HandlerNames.SERVER_DECODER), false),
                new PositionRule(
                        HandlerNames.ENCODER,
                        outboundOuter,
                        List.of("pe-encoder-", HandlerNames.SERVER_ENCODER),
                        false));
        this.atServer = new FlowRules(
                new PositionRule(HandlerNames.SERVER_DECODER, inboundOuter, List.of(), true),
                new PositionRule(HandlerNames.SERVER_ENCODER, outboundOuter, List.of(), true));
        this.atClient = new FlowRules(
                new PositionRule(HandlerNames.CLIENT_DECODER, INBOUND_FRAME, List.of("pre-pe-decoder-"), false),
                new PositionRule(HandlerNames.CLIENT_ENCODER, OUTBOUND_FRAME, List.of("pre-pe-encoder-"), false));
    }

    public FlowRules at(Position position) {
        return switch (position) {
            case DEFAULT -> atDefault;
            case SERVER -> atServer;
            case CLIENT -> atClient;
        };
    }

    private static List<String> with(List<String> frame, String translator) {
        List<String> outer = new ArrayList<>(frame);
        outer.add(translator);
        return List.copyOf(outer);
    }
}
