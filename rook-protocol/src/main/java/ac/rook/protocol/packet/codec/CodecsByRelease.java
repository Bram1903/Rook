/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.codec;

import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class CodecsByRelease {
    private final PacketType<?> type;
    private final List<Release> releases = new ArrayList<>();
    private final List<List<FieldCodecByProtocol>> described = new ArrayList<>();
    private final List<@Nullable PacketLayout> shared = new ArrayList<>();
    private boolean done;

    CodecsByRelease(PacketType<?> type) {
        this.type = type;
    }

    public void from(Release release, FieldCodecByProtocol... fieldCodecs) {
        if (done) {
            throw new IllegalStateException("Duplicate packet codecs of " + type);
        }
        if (!releases.isEmpty() && !release.protocol().isAfter(releases.getLast())) {
            throw new IllegalArgumentException("Expected the packet codec of " + type + " from " + release
                    + " after the one from " + releases.getLast());
        }
        List<FieldCodecByProtocol> line = List.of(fieldCodecs);
        releases.add(release);
        described.add(line);
        shared.add(sameOnEveryProtocol(line));
    }

    void described() {
        if (releases.isEmpty()) {
            throw new IllegalStateException("No packet codec for " + type);
        }
        done = true;
    }

    @Nullable
    PacketLayout at(ProtocolIds protocol) {
        int found = -1;
        for (int index = 0; index < releases.size() && protocol.protocol().isAtLeast(releases.get(index)); index++) {
            found = index;
        }
        if (found < 0) {
            return null;
        }
        PacketLayout same = shared.get(found);
        return same != null ? same : onProtocol(described.get(found), protocol);
    }

    private static @Nullable PacketLayout sameOnEveryProtocol(List<FieldCodecByProtocol> line) {
        List<FieldCodec> fieldCodecs = new ArrayList<>(line.size());
        for (FieldCodecByProtocol fieldCodec : line) {
            if (!(fieldCodec instanceof FieldCodec plain)) {
                return null;
            }
            fieldCodecs.add(plain);
        }
        return new PacketLayout(fieldCodecs);
    }

    private static PacketLayout onProtocol(List<FieldCodecByProtocol> line, ProtocolIds protocol) {
        List<FieldCodec> fieldCodecs = new ArrayList<>(line.size());
        for (FieldCodecByProtocol fieldCodec : line) {
            fieldCodecs.add(fieldCodec.on(protocol));
        }
        return new PacketLayout(fieldCodecs);
    }
}
