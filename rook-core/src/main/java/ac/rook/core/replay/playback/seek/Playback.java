/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.playback.seek;

import ac.rook.core.replay.recording.RecordingSource;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.recording.order.ClientOrder;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.core.replay.world.RecordedWorldTracker;
import ac.rook.protocol.packet.codec.PacketCodec;
import lombok.Getter;

import java.io.IOException;
import java.util.Optional;

public final class Playback {

    private final ClientOrder order;
    private final RecordedWorldTracker tracker;

    @Getter
    private final RecordedWorld world;

    @Getter
    private long nanos;

    private Playback(ClientOrder order, RecordedWorld world, PacketCodec codec, long nanos) {
        this.order = order;
        this.tracker = new RecordedWorldTracker(world, codec);
        this.world = world;
        this.nanos = nanos;
    }

    public static Playback start(RecordingSource source, PacketCodec codec) {
        RecordedWorld world = new RecordedWorld(codec.data(source.info().release()));
        return new Playback(new ClientOrder(source), world, codec, source.info().startNanos());
    }

    public static Playback from(Keyframe keyframe, RecordingSource source, PacketCodec codec) throws IOException {
        ClientOrder order = new ClientOrder(source, keyframe.order());
        return new Playback(order, keyframe.world().copy(), codec, keyframe.nanos());
    }

    public boolean readTo(long to, PlaybackListener listener) throws IOException {
        while (true) {
            Optional<RecordedPacket> next = order.peek();
            if (next.isEmpty()) {
                return false;
            }
            RecordedPacket packet = next.get();
            if (packet.nanos() > to) {
                nanos = to;
                return true;
            }
            order.next();
            nanos = packet.nanos();
            tracker.onPacket(packet);
            listener.onPacket(packet);
        }
    }

    Keyframe keyframe() {
        return new Keyframe(nanos, order.state(), world.copy());
    }
}
