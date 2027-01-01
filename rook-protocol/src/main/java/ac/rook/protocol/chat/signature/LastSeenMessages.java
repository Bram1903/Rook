/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.chat.signature;

import org.jspecify.annotations.Nullable;

import java.util.BitSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class LastSeenMessages {
    public static final LastSeenMessages EMPTY = new LastSeenMessages(0, new BitSet(), (byte) 0, List.of(), null);

    private final int offset;
    private final BitSet acknowledged;
    private final byte checksum;
    private final List<Entry> entries;
    private final @Nullable Entry lastReceived;

    private LastSeenMessages(
            int offset, BitSet acknowledged, byte checksum, List<Entry> entries, @Nullable Entry lastReceived) {
        this.offset = offset;
        this.acknowledged = (BitSet) acknowledged.clone();
        this.checksum = checksum;
        this.entries = List.copyOf(entries);
        this.lastReceived = lastReceived;
    }

    public int offset() {
        return offset;
    }

    public BitSet acknowledged() {
        return (BitSet) acknowledged.clone();
    }

    public byte checksum() {
        return checksum;
    }

    public LastSeenMessages withOffset(int offset) {
        return new LastSeenMessages(offset, acknowledged, checksum, entries, lastReceived);
    }

    public LastSeenMessages withAcknowledged(BitSet acknowledged) {
        return new LastSeenMessages(offset, acknowledged, checksum, entries, lastReceived);
    }

    public LastSeenMessages withChecksum(byte checksum) {
        return new LastSeenMessages(offset, acknowledged, checksum, entries, lastReceived);
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof LastSeenMessages seen
                && seen.offset == offset
                && seen.acknowledged.equals(acknowledged)
                && seen.checksum == checksum
                && seen.entries.equals(entries)
                && Objects.equals(seen.lastReceived, lastReceived);
    }

    @Override
    public int hashCode() {
        return Objects.hash(offset, acknowledged, checksum, entries, lastReceived);
    }

    @Override
    public String toString() {
        return "LastSeenMessages[offset=" + offset + ", acknowledged=" + acknowledged + ", checksum=" + checksum
                + ", entries=" + entries + ", lastReceived=" + lastReceived + "]";
    }

    public record Entry(UUID profileId, MessageSignature lastSignature) {
        public Entry {
            Objects.requireNonNull(profileId);
            Objects.requireNonNull(lastSignature);
        }
    }
}
