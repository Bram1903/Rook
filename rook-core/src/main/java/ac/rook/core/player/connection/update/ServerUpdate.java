/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.update;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.state.TriState;
import lombok.AccessLevel;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

@Getter
public abstract class ServerUpdate {

    private final @Nullable TrackedEntity source;

    private long number;
    private long ping;
    private long sentAt;

    private TriState applied = TriState.FALSE;

    @Getter(AccessLevel.NONE)
    private @Nullable PossiblePosition sourcePosition;

    protected ServerUpdate(@Nullable TrackedEntity source) {
        this.source = source;
    }

    void sent(long number, long ping, long sentAt) {
        this.number = number;
        this.ping = ping;
        this.sentAt = sentAt;
    }

    void applied(TriState applied) {
        this.applied = applied;
        includeSourcePosition();
    }

    // a packet is handled ahead of the tick, so its source is still where the tick before left it
    void includeSourcePosition() {
        if (source == null || applied.isFalse()) {
            return;
        }
        PossiblePosition now = source.position().now();
        if (sourcePosition == null) {
            sourcePosition = new PossiblePosition(now);
        } else {
            sourcePosition.include(now);
        }
    }

    public @Nullable PossiblePosition sourcePosition() {
        return sourcePosition != null || source == null
                ? sourcePosition
                : source.position().now();
    }
}
