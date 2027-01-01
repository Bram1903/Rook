/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.replay;

import ac.rook.api.replay.RookReplay;
import ac.rook.api.user.RookUser;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Getter
@RequiredArgsConstructor
public final class PaperReplay implements RookReplay {

    private final Path file;
    private final String recordedPlayer;
    private final RookUser host;
    private final List<RookUser> guests = new CopyOnWriteArrayList<>();

    private volatile boolean active;

    @Override
    public List<RookUser> guests() {
        return List.copyOf(guests);
    }

    void entered(RookUser user) {
        if (user.equals(host)) {
            active = true;
        } else {
            guests.add(user);
        }
    }

    void left(RookUser user) {
        if (user.equals(host)) {
            active = false;
        } else {
            guests.remove(user);
        }
    }
}
