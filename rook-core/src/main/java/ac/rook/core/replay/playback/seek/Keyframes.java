/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.playback.seek;

import ac.rook.core.recording.limit.SessionLimit;
import ac.rook.core.replay.recording.RecordingSource;
import ac.rook.protocol.packet.codec.PacketCodec;
import lombok.Getter;

import java.io.IOException;
import java.util.Optional;

public final class Keyframes {

    private static final long MAX_NANOS = 2 * SessionLimit.MAX_NANOS; // a detection keeps one open past its limit

    private final RecordingSource source;
    private final PacketCodec codec;
    private final SpacedKeyframes keyframes;

    @Getter
    private final LoadedTimes loadedTimes;

    @Getter
    private final long endNanos;

    private Keyframes(
            RecordingSource source,
            PacketCodec codec,
            SpacedKeyframes keyframes,
            LoadedTimes loadedTimes,
            long endNanos) {
        this.source = source;
        this.codec = codec;
        this.keyframes = keyframes;
        this.loadedTimes = loadedTimes;
        this.endNanos = endNanos;
    }

    public static Keyframes read(RecordingSource source, PacketCodec codec) throws IOException {
        SpacedKeyframes keyframes = new SpacedKeyframes();
        LoadedTimesTracker loaded = new LoadedTimesTracker();
        Playback playback = Playback.start(source, codec);
        PlaybackListener read = packet -> loaded.update(playback.world(), packet.nanos());
        while (playback.readTo(playback.nanos() + keyframes.spacingNanos(), read)) {
            if (playback.nanos() - source.info().startNanos() > MAX_NANOS) {
                throw new IOException("The recording has a packet more than a day after its start");
            }
            if (playback.world().player().joined()) {
                keyframes.add(playback.keyframe());
            }
        }
        return new Keyframes(source, codec, keyframes, loaded.end(playback.nanos()), playback.nanos());
    }

    public long startNanos() {
        return source.info().startNanos();
    }

    public Optional<Playback> start(long nanos) throws IOException {
        return loadedTimes.isEmpty() ? Optional.empty() : Optional.of(seek(loadedTimes.after(nanos)));
    }

    public Playback seek(long nanos) throws IOException {
        Optional<Keyframe> before = keyframes.before(nanos);
        Playback playback =
                before.isPresent() ? Playback.from(before.get(), source, codec) : Playback.start(source, codec);
        playback.readTo(nanos, _ -> {});
        return playback;
    }
}
