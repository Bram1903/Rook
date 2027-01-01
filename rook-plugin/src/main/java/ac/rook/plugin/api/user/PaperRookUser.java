/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.user;

import ac.rook.api.alert.setting.RookAlertSettings;
import ac.rook.api.check.RookCheck;
import ac.rook.api.replay.RookReplay;
import ac.rook.api.user.RookUser;
import ac.rook.api.version.RookClientVersion;
import ac.rook.core.alert.PlayerStats;
import ac.rook.core.check.violation.level.StoredLevels;
import ac.rook.core.config.mod.ListedMod;
import ac.rook.core.player.RookPlayer;
import ac.rook.plugin.api.alert.setting.PaperAlertSettings;
import ac.rook.plugin.api.check.PaperRookChecks;
import ac.rook.plugin.api.check.PaperRookViolations;
import ac.rook.plugin.api.exemption.PaperRookExemptions;
import ac.rook.plugin.api.mitigation.PaperRookMitigations;
import ac.rook.plugin.api.request.PlayerAccess;
import ac.rook.plugin.api.version.PaperClientVersion;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;

@Getter
final class PaperRookUser implements RookUser {

    private final PlayerAccess access;
    private final long joinedNanos;
    private final PaperRookChecks checks;
    private final UUID uuid;
    private final String name;
    private final RookClientVersion clientVersion;
    private final PaperRookMitigations mitigations;
    private final PaperRookExemptions exemptions;
    private final PaperRookViolations violations;
    private final RookAlertSettings alertSettings;

    @Setter(AccessLevel.PACKAGE)
    private volatile @Nullable RookReplay replay;

    PaperRookUser(
            PlayerAccess access,
            PaperRookChecks checks,
            StoredLevels storedLevels,
            AlertViewers viewers,
            UserEvents events) {
        this.access = access;
        this.joinedNanos = access.nanos();
        this.checks = checks;
        this.uuid = access.player().user().uniqueId();
        this.name = access.player().user().name();
        this.clientVersion = PaperClientVersion.of(access.player());
        this.mitigations = new PaperRookMitigations(this, access, checks, events.mitigations());
        this.exemptions = new PaperRookExemptions(this, access, checks, events.exemptions());
        this.violations = new PaperRookViolations(this, access, checks, storedLevels, events.violations());
        this.alertSettings = new PaperAlertSettings(viewers, uuid);
    }

    @Override
    public Optional<Duration> latency() {
        int ping = access.player().latency().ping();
        return ping == PlayerStats.UNMEASURED ? Optional.empty() : Optional.of(Duration.ofMillis(ping));
    }

    @Override
    public Optional<String> brand() {
        return Optional.ofNullable(access.player().user().clientBrand());
    }

    @Override
    public List<String> mods() {
        return access.player().mods().found().stream().map(ListedMod::name).toList();
    }

    @Override
    public OptionalDouble sensitivity() {
        return access.player().checks().aim().measuredSensitivity().value();
    }

    @Override
    public int flagCount() {
        return access.player().violations().flags();
    }

    @Override
    public int violations(RookCheck check) {
        return access.player().violations().level(checks.index(check), access.nanos());
    }

    @Override
    public boolean connected() {
        return !access.player().disconnected();
    }

    @Override
    public boolean connectionPaused() {
        return access.player().connectionLimits().pausedConnection().paused();
    }

    @Override
    public Optional<RookReplay> replay() {
        return Optional.ofNullable(replay);
    }

    Duration onlineTime() {
        return Duration.ofNanos(access.nanos() - joinedNanos);
    }

    boolean of(RookPlayer player) {
        return access.player() == player;
    }

    void pluginDisabled(Plugin plugin) {
        mitigations.pluginDisabled(plugin);
        exemptions.pluginDisabled(plugin);
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof PaperRookUser user && of(user.access.player());
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(access.player());
    }

    @Override
    public String toString() {
        return name;
    }
}
