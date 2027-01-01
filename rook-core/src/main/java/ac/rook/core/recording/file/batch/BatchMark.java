/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.batch;

import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.schema.Schema;

import java.util.Set;

public enum BatchMark {
    FLAG,
    MITIGATION,
    STOPPED,
    HIT,
    CHAT,
    PUNISHMENT,
    NEW_WORLD,
    PLUGIN;

    private static final Set<String> HITS = Set.of("minecraft:attack", "minecraft:interact");
    private static final Set<String> NEW_WORLDS = Set.of("minecraft:login", "minecraft:respawn");

    public int bit() {
        return 1 << ordinal();
    }

    public boolean in(int marks) {
        return (marks & bit()) != 0;
    }

    public static int of(Schema schema) {
        return switch (schema) {
            case Schema.Packet packet -> of(packet);
            case Schema.Event event -> of(event.name());
            case Schema.Unknown _ -> 0;
        };
    }

    private static int of(String event) {
        return switch (event) {
            case "flag" -> FLAG.bit();
            case "mitigate", "setback" -> MITIGATION.bit();
            case "drop", "stopped" -> STOPPED.bit();
            case "hit" -> HIT.bit();
            case "chat" -> CHAT.bit();
            case "punish", "punished", "external-punishment", "disconnect" -> PUNISHMENT.bit();
            case "plugin-entry" -> PLUGIN.bit();
            default -> 0;
        };
    }

    private static int of(Schema.Packet packet) {
        int marks = (packet.description().flags() & FileRecord.Packet.CANCELLED) != 0 ? STOPPED.bit() : 0;
        if (packet.clientbound() && packet.description().phase().equals("play") && NEW_WORLDS.contains(packet.name())) {
            marks |= NEW_WORLD.bit();
        }
        if (!packet.clientbound() && HITS.contains(packet.name())) {
            marks |= HIT.bit();
        }
        return marks;
    }
}
