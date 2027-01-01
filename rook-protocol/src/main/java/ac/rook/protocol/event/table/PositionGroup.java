/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.event.table;

import ac.rook.protocol.user.pipeline.Position;

import java.util.EnumSet;
import java.util.Set;

public enum PositionGroup {
    CLIENT(Position.CLIENT),
    SERVER(Position.SERVER),
    DEFAULT(Position.DEFAULT),
    CLIENT_AND_DEFAULT(Position.DEFAULT, Position.CLIENT),
    DEFAULT_AND_SERVER(Position.DEFAULT, Position.SERVER),
    ALL(Position.DEFAULT, Position.CLIENT, Position.SERVER);

    private final Position position;
    private final Set<Position> positions;

    PositionGroup(Position position, Position... others) {
        this.position = position;
        this.positions = EnumSet.of(position, others);
    }

    public static PositionGroup atDefault(boolean client, boolean server) {
        if (client) {
            return server ? ALL : CLIENT_AND_DEFAULT;
        }
        return server ? DEFAULT_AND_SERVER : DEFAULT;
    }

    public Position position() {
        return position;
    }

    public boolean contains(Position position) {
        return positions.contains(position);
    }
}
