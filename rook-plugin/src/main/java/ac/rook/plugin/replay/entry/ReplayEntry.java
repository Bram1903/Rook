/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.entry;

import ac.rook.api.replay.RookReplayFailure;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.command.replay.BusyState;
import ac.rook.core.config.message.command.replay.ReplayText;
import ac.rook.plugin.player.OnlinePlayers;
import ac.rook.plugin.text.Placeholders;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.Optional;

// whether a player can watch a replay now, on their thread. A replay is open from the moment they start it
public final class ReplayEntry {

    private final ConfigHolder config;
    private final OnlinePlayers online;
    private final EntryRules rules;
    private final OpenReplays open = new OpenReplays();

    public ReplayEntry(ConfigHolder config, OnlinePlayers online, EntryRules rules) {
        this.config = config;
        this.online = online;
        this.rules = rules;
    }

    public Optional<Watcher> watcher(Player player) {
        return Optional.ofNullable(online.of(player)).map(checked -> new Watcher(player, checked));
    }

    public boolean watches(Player player) {
        return open.has(player);
    }

    // returns why not, and is empty once a replay is open for them
    public Optional<ReplayDenial> start(Watcher watcher) {
        Optional<ReplayDenial> denial = entryDenial(watcher);
        if (denial.isPresent()) {
            return denial;
        }
        int max = config.current().recordings().maxReplays();
        return open.start(watcher.player(), max)
                ? Optional.empty()
                : Optional.of(ReplayDenial.of(
                        RookReplayFailure.TOO_MANY_REPLAYS, text().full(), "count", Integer.toString(max)));
    }

    // as a guest, whose host's replay is counted already
    public Optional<ReplayDenial> join(Watcher guest) {
        Optional<ReplayDenial> denial = entryDenial(guest);
        if (denial.isEmpty()) {
            open.join(guest.player());
        }
        return denial;
    }

    // checked again before they enter, since opening a recording takes a while
    public Optional<ReplayDenial> denial(Watcher watcher) {
        return rules.denial(watcher).map(this::notWhile);
    }

    public void end(Watcher watcher) {
        open.end(watcher.player());
    }

    private Optional<ReplayDenial> entryDenial(Watcher watcher) {
        return watches(watcher.player())
                ? Optional.of(ReplayDenial.of(RookReplayFailure.ALREADY_WATCHING, text().watching()))
                : denial(watcher);
    }

    private ReplayDenial notWhile(BusyState state) {
        ReplayText text = text();
        Component shown = Placeholders.message(text.states().get(state));
        RookReplayFailure failure = switch (state) {
            case RECORDED -> RookReplayFailure.BEING_RECORDED;
            case DEAD -> RookReplayFailure.DEAD;
        };
        return new ReplayDenial(failure, Placeholders.message(text.notWhile(), Placeholders.tag("state", shown)));
    }

    private ReplayText text() {
        return config.current().messages().command().replay();
    }
}
