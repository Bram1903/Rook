/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.punishment.external;

import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

// the punishment commands Rook runs, so a kick or ban they cause is not recorded as one by somebody else
public final class RookCommands {

    // a ban plugin writes to its database first, and punishes on another thread or in a later tick
    private static final Duration SPAN = Duration.ofSeconds(5);

    private final RecentPlayers recent;
    private final BooleanSupplier onCommandThread;
    private volatile @Nullable Thread running;

    public RookCommands(BooleanSupplier onCommandThread, LongSupplier clock) {
        this.recent = new RecentPlayers(SPAN, clock);
        this.onCommandThread = onCommandThread;
    }

    public void run(UUID player, Runnable command) {
        recent.add(player);
        running = Thread.currentThread();
        try {
            command.run();
        } finally {
            running = null;
        }
    }

    boolean caused(UUID player, ExternalPunishment punishment) {
        if (running == Thread.currentThread()) {
            return true;
        }
        return !punishment.byPlayer() && mayComeLater(punishment) && recent.has(player);
    }

    // the server's kick or ban runs inside its command, but on Folia on the thread of the player's region
    private boolean mayComeLater(ExternalPunishment punishment) {
        return !punishment.source().equals(ExternalPunishment.SERVER) || !onCommandThread.getAsBoolean();
    }
}
