/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.violation;

import ac.rook.core.alert.PlayerStats;
import ac.rook.core.check.config.CheckConfig;
import ac.rook.core.check.config.Threshold;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.punishment.ExecutedPunishment;
import ac.rook.core.check.punishment.PunishmentCommand;
import ac.rook.core.check.punishment.PunishmentStep;
import ac.rook.core.check.punishment.StartedPunishment;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.level.CarriedLevels;
import ac.rook.core.check.violation.level.ClearedLevels;
import ac.rook.core.check.violation.level.PlayerLevels;
import ac.rook.core.check.violation.level.PluginLevel;
import ac.rook.core.check.violation.level.StoredLevel;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.config.mod.ListedMod;
import ac.rook.core.exemption.Exempt;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.recording.Recording;
import ac.rook.core.request.Requester;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public final class Violations {

    public static final int NOT_FLAGGED = 0;

    private final RookPlayer player;
    private final CheckRegistry registry;
    private final ConfigHolder config;
    private final ViolationListener listener;

    @Getter
    private final String client;

    private final PlayerLevels levels;
    private final CarriedLevels carried;
    private final UnalertedFlags unalerted;
    private final FlagLimit flagLimit;
    private final AtomicInteger flags = new AtomicInteger();
    private final int[] raised;

    public Violations(RookPlayer player, CheckRegistry registry, ConfigHolder config, ViolationListener listener) {
        this.player = player;
        this.registry = registry;
        this.config = config;
        this.listener = listener;
        this.client = client(player.user().protocol());
        this.levels = new PlayerLevels(registry);
        this.carried = new CarriedLevels(registry.names());
        this.unalerted = new UnalertedFlags(registry.names(), levels);
        this.flagLimit = new FlagLimit(player);
        this.raised = new int[registry.names().count()];
    }

    public int flag(int index, String reason, String details, long nanos) {
        CheckInfo info = registry.info(index);
        if (player.exemptions().covers(info, Exempt.CHECK, nanos)) {
            return NOT_FLAGGED;
        }
        Violation violation = violation(info, reason, level(index, nanos) + 1, raised[index] + 1, details);
        if (cancelled(violation, nanos)) {
            return NOT_FLAGGED;
        }

        RookConfig current = config.current();
        CheckConfig check = current.check(index);
        int level = levels.raise(index, current.violations(), nanos);
        int punishLevel = check.punishApart() ? level : levels.raiseFamily(index, current.violations(), nanos);
        flags.incrementAndGet();
        raised[index]++;
        player.recording().event(Violation.FLAG, violation, nanos);
        boolean carries = carried.take(index, current);
        boolean punishes =
                current.violations().punish() && punishes(violation, check.punish(), punishLevel, carries, nanos);
        FlagGroup alerted = alerted(index, violation, current, punishes, nanos);
        listener.flag(player, violation, alerted != null);
        if (alerted != null) {
            player.recording().event(Violation.ALERT, violation, nanos);
            listener.alert(player, violation, alerted);
        }
        if (punishes) {
            punish(violation, check.punish(), punishLevel, carries, nanos);
        }
        flagLimit.flagged(info, current.violations().maxFlags(), nanos);
        return violation.level();
    }

    private Violation violation(CheckInfo check, String reason, int level, int raised, String details) {
        return new Violation(
                player.user().uniqueId(),
                player.user().name(),
                client,
                PlayerStats.of(player),
                check,
                reason,
                level,
                raised,
                details);
    }

    private boolean cancelled(Violation violation, long nanos) {
        return player.recording()
                .cancelled(
                        listener.cancelledBy(player, violation),
                        "flag",
                        violation.check().configName(),
                        violation.reasonAndDetails(),
                        nanos);
    }

    private @Nullable FlagGroup alerted(
            int index, Violation violation, RookConfig config, boolean punishes, long nanos) {
        if (player.exemptions().covers(violation.check(), Exempt.ALERT, nanos)) {
            return null;
        }
        unalerted.add(index);
        int level = unalerted.level(index, config, nanos);
        Threshold alert = config.check(index).alert();
        boolean alerts = alert.reached(level) || punishes && level < alert.at();
        return alerts ? unalerted.take(index, level, raised, config) : null;
    }

    private boolean punishes(Violation violation, List<PunishmentStep> steps, int level, boolean carries, long nanos) {
        for (int index = 0; index < steps.size(); index++) {
            if (due(steps.get(index), steps, level, carries)) {
                return !player.exemptions().covers(violation.check(), Exempt.PUNISHMENT, nanos);
            }
        }
        return false;
    }

    private static boolean due(PunishmentStep step, List<PunishmentStep> steps, int level, boolean carries) {
        boolean missed = carries && step.threshold().passed(level) && step.last(steps);
        return (missed || step.threshold().reached(level)) && !step.run().isEmpty();
    }

    private void punish(Violation violation, List<PunishmentStep> steps, int level, boolean carries, long nanos) {
        for (PunishmentStep step : steps) {
            if (due(step, steps, level, carries)) {
                StartedPunishment started =
                        new StartedPunishment(violation.check().configName(), level, step.run(), false);
                player.recording().event(StartedPunishment.TYPE, started, nanos);
                run(violation, step.run(), step.last(steps), nanos);
            }
        }
    }

    private void run(Violation violation, String run, boolean clears, long nanos) {
        PunishmentCommand command = config.current().commands().get(run);
        if (command != null && listener.punish(player, violation, command)) {
            punished(new ExecutedPunishment(command.type(), run, clears), nanos);
        }
    }

    // the packet's time on the player's thread, and the clock the packets are timed with on any other
    public int level(int index, long nanos) {
        return levels.level(index, config.current().violations(), nanos);
    }

    public int vehicleLevel(long nanos) {
        return levels.vehicleLevel(config.current().violations(), nanos);
    }

    public void restore(List<StoredLevel> stored, long nanos) {
        for (StoredLevel level : stored) {
            levels.restore(level);
            if (!level.family()) {
                registry.names().find(level.name()).ifPresent(index -> carried.set(index, true));
            }
            player.recording().event(StoredLevel.TYPE, level, nanos);
        }
    }

    public void set(String check, int level, Requester plugin, long nanos) {
        player.recording().event(PluginLevel.TYPE, new PluginLevel(check, level, plugin.name()), nanos);
        registry.names().find(check).ifPresent(index -> {
            levels.set(index, level, config.current(), nanos);
            carried.set(index, level > 0);
        });
    }

    public void clear(Requester plugin, long nanos) {
        levels.clear();
        carried.clear();
        unalerted.clear();
        player.recording().event(ClearedLevels.TYPE, new ClearedLevels(plugin.name()), nanos);
    }

    // flags since the join, which no decay or punishment takes away. Safe on any thread
    public int flags() {
        return flags.get();
    }

    public void punished(ExecutedPunishment punishment, long nanos) {
        player.recording().event(ExecutedPunishment.TYPE, punishment, nanos);
        if (punishment.clears()
                && !player.recording()
                        .cancelled(
                                listener.clearCancelledBy(player),
                                "clear-violations",
                                punishment.type().name(),
                                "",
                                nanos)) {
            levels.clear();
            carried.clear();
            unalerted.clear();
        }
    }

    public void disconnect(CheckInfo check, ListedMod mod, int level, long nanos) {
        Recording recording = player.recording();
        if (config.current().violations().punish()
                && recording.punishes()
                && !player.exemptions().covers(check, Exempt.PUNISHMENT, nanos)) {
            recording.event(StartedPunishment.TYPE, new StartedPunishment(check.configName(), level, "", true), nanos);
            listener.disconnect(player, mod);
        }
    }

    public List<StoredLevel> stored(long nanos) {
        return levels.stored(config.current().violations(), nanos);
    }

    private static String client(Protocol protocol) {
        Release newest = protocol.newest();
        return newest == null ? Integer.toString(protocol.number()) : newest.name();
    }
}
