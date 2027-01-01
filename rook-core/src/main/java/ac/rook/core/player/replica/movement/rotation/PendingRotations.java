/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.rotation;

import ac.rook.protocol.geometry.direction.Rotation;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

// ClientPacketListener.handleRotatePlayer: the client responds to a rotation at once with a packet that holds it
public final class PendingRotations {

    private final List<ServerRotation> pending = new ArrayList<>();

    @Getter
    private long ignored;

    void sent(ServerRotation rotation) {
        pending.add(rotation);
    }

    void moved(Rotation rotation) {
        for (int index = 0; index < pending.size(); index++) {
            if (pending.get(index).matches(rotation)) {
                pending.remove(index);
                return;
            }
        }
    }

    void due(ServerRotation rotation) {
        if (!pending.isEmpty() && pending.getFirst() == rotation) {
            pending.removeFirst();
            ignored++;
        }
    }

    void newPlayer() {
        pending.clear();
    }
}
