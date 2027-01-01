/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.screen;

import ac.rook.core.config.message.command.replay.ReplayText;
import ac.rook.core.replay.playback.ReplayStatus;
import ac.rook.plugin.replay.alert.RecordedAlertFormat;
import ac.rook.plugin.replay.alert.ReplayTime;
import ac.rook.plugin.replay.file.ViewedReplay;
import ac.rook.plugin.runtime.Services;
import ac.rook.plugin.text.Placeholders;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

// on the player's thread
final class ReplayBar {

    private static final int REFRESH_TICKS = 5;

    private final Services rook;
    private final Player player;
    private final ViewedReplay replay;
    private final BossBar bar = BossBar.bossBar(Component.empty(), 0.0F, BossBar.Color.WHITE, BossBar.Overlay.PROGRESS);
    private final RecordedAlertFormat alerts;
    private @Nullable ScheduledTask refresh;

    ReplayBar(Services rook, Player player, ViewedReplay replay) {
        this.rook = rook;
        this.player = player;
        this.replay = replay;
        this.alerts = new RecordedAlertFormat(rook.config(), rook.registry());
    }

    void show() {
        update();
        player.showBossBar(bar);
        refresh =
                player.getScheduler().runAtFixedRate(rook.plugin(), _ -> update(), null, REFRESH_TICKS, REFRESH_TICKS);
    }

    void hide() {
        if (refresh != null) {
            refresh.cancel();
            refresh = null;
            player.hideBossBar(bar);
        }
    }

    private void update() {
        ReplayStatus status = replay.replay().status();
        ReplayText text = rook.config().current().messages().command().replay();
        Component name = Placeholders.message(
                status.paused() ? text.barPaused() : text.bar(),
                "player",
                replay.player(),
                "time",
                ReplayTime.text(status.nanos()),
                "length",
                ReplayTime.text(status.lengthNanos()),
                "speed",
                status.speed().text());
        Component next = replay.replay()
                .replay()
                .nextFlag()
                .filter(_ -> replay.showsFlagsTo(player))
                .map(alerts::next)
                .orElse(Component.empty());
        bar.name(name.append(next));
        bar.progress(progress(status));
    }

    private static float progress(ReplayStatus status) {
        return status.lengthNanos() > 0
                ? Math.clamp((float) ((double) status.nanos() / status.lengthNanos()), 0.0F, 1.0F)
                : 1.0F;
    }
}
