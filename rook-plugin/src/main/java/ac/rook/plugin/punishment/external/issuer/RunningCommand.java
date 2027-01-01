/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.punishment.external.issuer;

import ac.rook.plugin.punishment.external.ExternalPunishment;
import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;

// the last command that was typed. It runs right after its event, so in the same tick and on the same thread
public final class RunningCommand {

    private static final Set<String> KICK = Set.of("kick", "minecraft:kick");

    // on Folia the server's kick only comes once the region of the player ticks, on another thread
    private static final Duration KICK_SPAN = Duration.ofSeconds(1);

    private final IntSupplier tick;
    private final LongSupplier clock;
    private volatile @Nullable Typed last;

    public RunningCommand(IntSupplier tick, LongSupplier clock) {
        this.tick = tick;
        this.clock = clock;
    }

    // plugin is the one the command belongs to, or Server
    public void started(Issuer issuer, String plugin, String command) {
        List<String> words = List.of(command.split(" "));
        last = new Typed(issuer, plugin, words, Thread.currentThread(), tick.getAsInt(), clock.getAsLong());
    }

    public void ended() {
        last = null;
    }

    // empty unless the running command is one of the plugin that kicks the player, and names the player
    public Optional<Issuer> issuerOfKick(String plugin, String player) {
        return Optional.ofNullable(last)
                .filter(typed -> typed.kicks(plugin) && typed.names(player))
                .filter(typed -> plugin.equals(ExternalPunishment.SERVER) ? mayKick(typed) : runs(typed))
                .map(Typed::issuer);
    }

    private boolean runs(Typed typed) {
        return typed.thread() == Thread.currentThread() && typed.tick() == tick.getAsInt();
    }

    private boolean mayKick(Typed typed) {
        return clock.getAsLong() - typed.nanos() <= KICK_SPAN.toNanos();
    }

    private record Typed(Issuer issuer, String plugin, List<String> words, Thread thread, int tick, long nanos) {

        private boolean kicks(String by) {
            return plugin.equals(by)
                    && (!plugin.equals(ExternalPunishment.SERVER)
                            || KICK.contains(words.getFirst().toLowerCase(Locale.ROOT)));
        }

        private boolean names(String player) {
            return words.stream().skip(1).anyMatch(word -> word.equalsIgnoreCase(player) || word.startsWith("@"));
        }
    }
}
