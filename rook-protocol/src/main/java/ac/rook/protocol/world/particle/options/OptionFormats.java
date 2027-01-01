/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.particle.options;

import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.particle.ParticleType;

import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

public final class OptionFormats {

    private final OptionsFormat first;
    private final NavigableMap<Release, OptionsFormat> later = new TreeMap<>();

    public OptionFormats(OptionsFormat first) {
        this.first = first;
    }

    public OptionFormats from(Release release, OptionsFormat format) {
        later.put(release, format);
        return this;
    }

    public OptionsCodec on(ParticleType type, ProtocolIds protocol) {
        for (Map.Entry<Release, OptionsFormat> change : later.descendingMap().entrySet()) {
            if (protocol.protocol().isAtLeast(change.getKey())) {
                return change.getValue().on(type, protocol);
            }
        }
        return first.on(type, protocol);
    }
}
