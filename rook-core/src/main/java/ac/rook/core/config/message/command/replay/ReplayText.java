/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.command.replay;

import ac.rook.core.config.message.Message;
import ac.rook.core.replay.viewer.control.Control;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

import static ac.rook.core.config.message.Prefix.LABEL;
import static ac.rook.core.config.message.Prefix.OFF;
import static ac.rook.core.config.message.Prefix.ON;

public record ReplayText(
        Message left,
        Message watching,
        Message notWatching,
        Message onlyHost,
        Message notWhile,
        Map<BusyState, Message> states,
        Message full,
        Message cancelled,
        Message unsupported,
        Message downloading,
        Message noRecording,
        Message otherRelease,
        Message otherDataPacks,
        Message inNoWorld,
        Message failed,
        Message cutOff,
        Message damaged,
        Message broken,
        Message noResponse,
        Message hudEnabled,
        Message hudDisabled,
        Message bar,
        Message barPaused,
        Message barFlag,
        ReplayAlertText alert,
        ReplayChatText chat,
        ReplayMitigationText mitigation,
        ReplayInviteText invite,
        Map<Control, Message> controls,
        Message kick) {

    public static final ReplayText DEFAULT = new ReplayText(
            LABEL.line("Left the replay"),
            OFF.line("You are already watching a replay"),
            OFF.line("You are not watching a replay"),
            OFF.line("Only the host can control the replay"),
            OFF.line("You cannot watch a replay while <rk_state>"),
            defaultStates(),
            OFF.line("Failed to start the replay: the limit of <rk_count> replays is reached"),
            OFF.line("Failed to start the replay: cancelled by <rk_plugin>"),
            OFF.line("Replays require Minecraft Java 1.21.4 or newer"),
            LABEL.line("Downloading the recording of <rk_player> (<rk_size> MiB)"),
            OFF.line("Recording not found: <rk_file>"),
            OFF.line("This recording was made on <rk_recorded>. Join with that version to watch it"),
            OFF.line("Failed to open the recording: missing data packs"),
            OFF.line("<rk_player> was not in a world <rk_seconds> seconds into the recording"),
            OFF.line("Failed to open the recording: <rk_cause>"),
            OFF.line("The recording was cut off at <rk_time>"),
            OFF.line("The recording is damaged at <rk_time>. The rest may be inaccurate"),
            OFF.line("Failed to continue the replay: <rk_cause>"),
            OFF.line("Failed to start the replay: your client did not respond"),
            ON.line("Showing the player's scoreboard, boss bars and tab list"),
            OFF.line("Hiding the player's scoreboard, boss bars and tab list"),
            Message.of("<label><rk_player>  <name><rk_time> / <rk_length>  <label><rk_speed>x"),
            Message.of("<label><rk_player>  <name><rk_time> / <rk_length>  <off>paused  <label><rk_speed>x"),
            Message.of("  <divider>│  <label>next flag <mark><rk_check> <name><rk_time>"),
            ReplayAlertText.DEFAULT,
            ReplayChatText.DEFAULT,
            ReplayMitigationText.DEFAULT,
            ReplayInviteText.DEFAULT,
            defaultControls(),
            Message.of("<label>Failed to leave the replay. Please rejoin"));

    private static Map<BusyState, Message> defaultStates() {
        Map<BusyState, Message> states = new EnumMap<>(BusyState.class);
        states.put(BusyState.RECORDED, Message.of("being recorded"));
        states.put(BusyState.DEAD, Message.of("dead"));
        return Collections.unmodifiableMap(states);
    }

    private static Map<Control, Message> defaultControls() {
        Map<Control, Message> names = new EnumMap<>(Control.class);
        names.put(Control.GUI, Message.of("<mark>Options"));
        names.put(Control.BACK, Message.of("<name>Back 5 seconds <divider>│ <body>left click: 1 tick"));
        names.put(Control.PAUSE, Message.of("<name>Pause or play"));
        names.put(Control.FORWARD, Message.of("<name>Forward 5 seconds <divider>│ <body>left click: 1 tick"));
        names.put(Control.LEAVE, Message.of("<off>Leave"));
        return Collections.unmodifiableMap(names);
    }
}
