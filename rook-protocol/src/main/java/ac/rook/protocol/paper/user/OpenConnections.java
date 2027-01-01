/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.paper.user;

import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.logging.Logger;

// the players online before Rook was enabled, whose connections it never injected
public final class OpenConnections {
    private final List<Player> players;

    private OpenConnections(List<Player> players) {
        this.players = players;
    }

    public static OpenConnections of(Collection<? extends Player> online, Predicate<Player> hasClient) {
        return new OpenConnections(
                online.stream().<Player>map(player -> player).filter(hasClient).toList());
    }

    // a player's kick is written on its channel's thread before the close behind it, so the player reads the reason
    public void close(PlayerKick kick, Logger logger) {
        for (Player player : players) {
            kick.kick(player);
        }
        int closed = players.size();
        if (closed > 0) {
            logger.warning("Closed " + String.format(Locale.ROOT, "%,d", closed)
                    + (closed == 1 ? " connection" : " connections") + " open before Rook was enabled");
        }
    }
}
