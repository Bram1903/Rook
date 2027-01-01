/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.registry;

import ac.rook.core.check.Check;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

public final class PacketChecks {

    private static final int[] NONE = {};

    private final Map<PacketType<?>, int[]> byType = new HashMap<>();

    PacketChecks(List<RegisteredCheck> registered) {
        List<Check> checks = new ArrayList<>(registered.size());
        for (RegisteredCheck check : registered) {
            checks.add(check.factory().get());
        }
        for (PacketType<?> type : Play.Serverbound.types()) {
            byType.put(
                    type,
                    IntStream.range(0, checks.size())
                            .filter(index -> reads(checks.get(index), type))
                            .toArray());
        }
    }

    public int[] of(PacketType<?> type) {
        return byType.getOrDefault(type, NONE);
    }

    private static boolean reads(Check check, PacketType<?> type) {
        return check instanceof PacketCheck<?> packetCheck
                && packetCheck.packetTypes().contains(type);
    }
}
