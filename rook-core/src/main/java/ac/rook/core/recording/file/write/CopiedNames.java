/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.write;

import ac.rook.core.recording.bytes.ByteReader;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.PacketNames;

import java.util.HashMap;
import java.util.Map;

// the names the packets of a copied file already have, as this build may not know the release
final class CopiedNames implements PacketNames {

    private final Map<Key, String> names = new HashMap<>();

    void add(FileRecord.Packet packet) {
        if (!packet.name().isEmpty() && packet.bytes().length > 0) {
            int id = (int) new ByteReader(packet.bytes()).varLong();
            names.putIfAbsent(new Key(packet.phase(), packet.clientbound(), id), packet.name());
        }
    }

    @Override
    public String name(String phase, boolean clientbound, int id) {
        return names.getOrDefault(new Key(phase, clientbound, id), UNKNOWN);
    }

    private record Key(String phase, boolean clientbound, int id) {}
}
