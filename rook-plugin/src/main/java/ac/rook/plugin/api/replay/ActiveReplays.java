/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.replay;

import ac.rook.api.replay.RookReplay;
import ac.rook.api.user.RookUser;
import ac.rook.plugin.api.user.PaperRookUsers;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

// what is watched on this server
public final class ActiveReplays {

    private final List<PaperReplay> active = new CopyOnWriteArrayList<>();

    public List<RookReplay> list() {
        return List.copyOf(active);
    }

    public void entered(RookUser user, PaperReplay replay) {
        replay.entered(user);
        PaperRookUsers.replay(user, replay);
        if (user.equals(replay.host())) {
            active.add(replay);
        }
    }

    public void left(RookUser user, PaperReplay replay) {
        replay.left(user);
        PaperRookUsers.replay(user, null);
        if (user.equals(replay.host())) {
            active.remove(replay);
        }
    }
}
