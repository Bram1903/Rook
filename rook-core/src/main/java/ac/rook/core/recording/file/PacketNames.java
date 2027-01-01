/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file;

import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.release.GameData;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

// what the client's release calls the packet of an id
@FunctionalInterface
public interface PacketNames {

    String UNKNOWN = "";
    Map<String, Phase> PHASES =
            Arrays.stream(Phase.values()).collect(Collectors.toUnmodifiableMap(Phase::id, Function.identity()));

    PacketNames NONE = (_, _, _) -> UNKNOWN;

    String name(String phase, boolean clientbound, int id);

    static PacketNames of(GameData data) {
        return (phase, clientbound, id) -> {
            PacketType<?> type = type(data, phase, clientbound, id);
            return type != null ? type.identifier().toString() : UNKNOWN;
        };
    }

    static @Nullable PacketType<?> type(GameData data, String phase, boolean clientbound, int id) {
        Phase byName = PHASES.get(phase);
        PacketFlow flow = clientbound ? PacketFlow.CLIENTBOUND : PacketFlow.SERVERBOUND;
        return byName != null ? data.packetType(byName, flow, id) : null;
    }
}
