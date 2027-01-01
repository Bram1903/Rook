/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.pipeline;

import ac.rook.protocol.netty.pipeline.rule.PositionRules;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.user.pipeline.Position;
import io.netty.channel.ChannelPipeline;

public final class HandlerPositions {
    private final ChannelPipeline pipeline;
    private final PositionRules rules;
    private final PositionChecks checks;
    private final HandlerPosition decoder;
    private final HandlerPosition encoder;

    public HandlerPositions(ChannelPipeline pipeline, PositionRules rules, PositionChecks checks) {
        this(pipeline, rules, checks, Position.DEFAULT);
    }

    private HandlerPositions(ChannelPipeline pipeline, PositionRules rules, PositionChecks checks, Position position) {
        this.pipeline = pipeline;
        this.rules = rules;
        this.checks = checks;
        this.decoder = new HandlerPosition(pipeline, rules.at(position).inbound(), checks);
        this.encoder = new HandlerPosition(pipeline, rules.at(position).outbound(), checks);
    }

    public HandlerPositions at(Position position) {
        return new HandlerPositions(pipeline, rules, checks, position);
    }

    public ChannelPipeline pipeline() {
        return pipeline;
    }

    public HandlerPosition decoder() {
        return decoder;
    }

    public HandlerPosition encoder() {
        return encoder;
    }

    public HandlerPosition of(PacketFlow flow) {
        return flow == PacketFlow.CLIENTBOUND ? encoder : decoder;
    }

    public void recheck() {
        decoder.recheck();
        encoder.recheck();
    }

    public void remove() {
        decoder.remove();
        encoder.remove();
    }
}
