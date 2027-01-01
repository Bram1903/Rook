/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.limit;

import lombok.Getter;

@Getter
public enum Limit {
    RESPONSE_TIMEOUT("latency.timeout", "Response Timeout", "Stopped responding for too long"),
    LAG_SPIKE("latency.stale-view", "Lag Spike", "Did not respond for 3 seconds"),
    LAG_COMPENSATION("latency.compensation", "Lag Compensation", "Hit a position the target left too long ago"),
    SERVER_REACH("latency.reach", "Server Reach", "Hit a target that is out of reach on the server"),
    WALL_HIT("latency.block", "Wall Hit", "Hit through a block the server already placed"),
    GHOST_PLACEMENT("latency.placement", "Ghost Placement", "Placed a block against a ghost block"),
    SLOT_DESYNC("latency.slot", "Slot Desync", "Used an item while the server changed the slot"),
    GHOST_BLOCK("placement.denied", "Ghost Block", "Moved on or through a ghost block"),
    GLIDE_DESYNC("glide.denied", "Glide Desync", "Glided with an elytra the server does not have"),
    LOADING_PUSH("loading.push", "Loading Push", "Was pushed too far while the world was loading"),
    UNLOADED_CHUNK("chunk.unloaded", "Unloaded Chunk", "Moved or clicked in a chunk that is not loaded"),
    DELAYED_KNOCKBACK("latency.knockback", "Delayed Knockback", "Delayed knockback while still moving"),
    DELAYED_UPDATE("latency.change", "Delayed Update", "Delayed a movement update while still moving"),
    PAUSED_CONNECTION("latency.paused", "Paused Connection", "Stopped responding to the server"),
    BLINK("latency.burst", "Blink", "Sent many ticks at once after sending nothing"),
    OUT_OF_ORDER("latency.order", "Out of Order", "Responded to pings or teleports in the wrong order"),
    CLICKS("clicks", "Click Limit", "Clicked faster than allowed"),
    FLAGS("flags", "Flag Limit", "Got too many flags in a short time"),
    CANCELLED_PACKETS("packets", "Packet Limit", "Had too many packets cancelled"),
    UNHANDLED_PACKET("packets.unhandled", "Unhandled Packet", "Sent a packet that caused an error");

    private final String key;
    private final String displayName;
    private final String description;

    Limit(String key, String displayName, String description) {
        this.key = key;
        this.displayName = displayName;
        this.description = description;
    }
}
