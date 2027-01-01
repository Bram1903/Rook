/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.replay;

import ac.rook.core.config.message.gui.GuiText;
import ac.rook.core.config.message.gui.record.ReplayOptionsText;
import ac.rook.core.replay.playback.PlaybackSpeed;
import ac.rook.core.replay.playback.Replay;
import ac.rook.core.replay.viewer.ReplayViewer;
import ac.rook.plugin.replay.alert.ReplayTime;
import ac.rook.plugin.staff.gui.view.Click;
import ac.rook.plugin.staff.gui.view.slot.Icon;
import ac.rook.plugin.staff.gui.view.slot.Slot;
import ac.rook.plugin.staff.gui.view.slot.Slots;
import ac.rook.plugin.text.Placeholders;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

// what only the host of a replay can do, since it changes for its guests too
final class HostOptions {

    private static final int SPEED = 19;
    private static final int TIME = 21;
    private static final int FLAGS = 23;
    private static final int INVITE = 25;

    private final ReplayGuis guis;
    private final ReplayViewer viewer;
    private final Replay replay;

    HostOptions(ReplayGuis guis, ReplayViewer viewer) {
        this.guis = guis;
        this.viewer = viewer;
        this.replay = viewer.replay().replay();
    }

    void show(PlaybackSpeed speed, Slots slots) {
        GuiText text = slots.text();
        ReplayOptionsText options = text.replayOptions();
        slots.set(SPEED, speed(speed, text));
        slots.set(TIME, time(options));
        slots.set(FLAGS, flags(options));
        slots.set(INVITE, invite(text));
    }

    private Slot speed(PlaybackSpeed speed, GuiText text) {
        ReplayOptionsText options = text.replayOptions();
        List<String> speeds = Arrays.stream(PlaybackSpeed.values())
                .map(each -> Placeholders.plain(Placeholders.message(options.speedOption(), "speed", each.text())))
                .toList();
        Icon icon = Icon.of(Material.SUGAR, options.speed())
                .choices(speeds, speed.ordinal(), text.controls(), options.speedHint());
        return Slot.of(icon).onClick(refreshed(replay::faster)).onRightClick(refreshed(replay::slower));
    }

    private Slot time(ReplayOptionsText text) {
        return Slot.of(Icon.of(Material.CLOCK, text.goTo()).line(text.goToHint()))
                .onClick(click -> click.prompt(text.goToPrompt(), typed -> goTo(click, typed, text)));
    }

    private void goTo(Click click, String typed, ReplayOptionsText text) {
        Optional<Duration> time = ReplayTime.read(typed);
        if (time.isPresent()) {
            click.close();
            replay.seekTo(time.get());
        } else {
            click.viewer().sendMessage(Placeholders.message(text.goToUnknown(), "time", typed));
        }
    }

    private Slot flags(ReplayOptionsText text) {
        int count = replay.flags().size();
        Icon icon = Icon.of(Material.BELL, text.flags(), "count", Integer.toString(count));
        if (count == 0) {
            return Slot.of(icon.line(text.noFlags()));
        }
        Component next = replay.nextFlag()
                .map(flag -> guis.alerts().line(text.nextFlag(), flag))
                .orElseGet(() -> Placeholders.message(text.noNextFlag()));
        return Slot.of(icon.line(next).gap().line(text.flagsHint()))
                .onClick(click -> click.open(guis.flags(viewer)))
                .onRightClick(ReplayGuis.closed(replay::seekNextFlag));
    }

    private Slot invite(GuiText text) {
        Icon icon = Icon.of(Material.NAME_TAG, text.replayOptions().invite())
                .line(text.replayOptions().inviteInfo())
                .gap()
                .line(text.controls().open());
        return Slot.of(icon).onClick(click -> click.open(guis.invite(click.viewer())));
    }

    private static Consumer<Click> refreshed(Runnable use) {
        return click -> {
            use.run();
            click.refresh();
        };
    }
}
