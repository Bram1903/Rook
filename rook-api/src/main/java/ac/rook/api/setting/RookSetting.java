/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.setting;

import ac.rook.api.check.RookCheck;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;
import java.util.Optional;

/**
 * A setting of Rook. Server settings are constants, and check settings come from methods such as
 * {@link #enabled(RookCheck)}. Immutable.
 *
 * <p>Not every option in the configuration files is available here. Later releases may add more.
 *
 * @param <T> the type of its value
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookSetting<T> {

    /**
     * Whether checks may mitigate.
     *
     * @since 1.0.0
     */
    RookSetting<Boolean> MITIGATE = new Setting<>("MITIGATE", Optional.empty());

    /**
     * Whether checks may start mitigations of a second or longer. Has no effect if {@link #MITIGATE} is off.
     *
     * @since 1.0.0
     */
    RookSetting<Boolean> LASTING_MITIGATIONS = new Setting<>("LASTING_MITIGATIONS", Optional.empty());

    /**
     * Whether checks may punish.
     *
     * @since 1.0.0
     */
    RookSetting<Boolean> PUNISH = new Setting<>("PUNISH", Optional.empty());

    /**
     * The minutes until a violation decays, {@code 0} for never.
     *
     * @since 1.0.0
     */
    RookSetting<Integer> VIOLATION_DECAY_MINUTES = new Setting<>("VIOLATION_DECAY_MINUTES", Optional.empty());

    /**
     * The minutes violations are stored after a player leaves, {@code 0} to not store them.
     *
     * @since 1.0.0
     */
    RookSetting<Integer> VIOLATION_KEEP_MINUTES = new Setting<>("VIOLATION_KEEP_MINUTES", Optional.empty());

    /**
     * The maximum number of flags within 10 seconds before a player is disconnected, {@code 0} for no limit.
     *
     * @since 1.0.0
     */
    RookSetting<Integer> MAX_FLAGS = new Setting<>("MAX_FLAGS", Optional.empty());

    /**
     * Whether connection limits cancel actions that are only possible because of a bad connection.
     *
     * @since 1.0.0
     */
    RookSetting<Boolean> MITIGATE_CONNECTION = new Setting<>("MITIGATE_CONNECTION", Optional.empty());

    /**
     * Whether the click limits apply.
     *
     * @since 1.0.0
     */
    RookSetting<Boolean> LIMIT_CLICKS = new Setting<>("LIMIT_CLICKS", Optional.empty());

    /**
     * The maximum left clicks per second, {@code 0} for no limit.
     *
     * @since 1.0.0
     */
    RookSetting<Integer> LEFT_CPS = new Setting<>("LEFT_CPS", Optional.empty());

    /**
     * The maximum right clicks per second, {@code 0} for no limit.
     *
     * @since 1.0.0
     */
    RookSetting<Integer> RIGHT_CPS = new Setting<>("RIGHT_CPS", Optional.empty());

    /**
     * The maximum left clicks per tick, {@code 0} for no limit.
     *
     * @since 1.0.0
     */
    RookSetting<Integer> LEFT_CLICKS_PER_TICK = new Setting<>("LEFT_CLICKS_PER_TICK", Optional.empty());

    /**
     * The maximum right clicks per tick, {@code 0} for no limit.
     *
     * @since 1.0.0
     */
    RookSetting<Integer> RIGHT_CLICKS_PER_TICK = new Setting<>("RIGHT_CLICKS_PER_TICK", Optional.empty());

    /**
     * Returns the setting for whether a check is enabled.
     *
     * @param check the check
     * @return the setting
     * @since 1.0.0
     */
    static RookSetting<Boolean> enabled(RookCheck check) {
        return new Setting<>("ENABLED", Optional.of(check));
    }

    /**
     * Returns the setting for whether a check may mitigate. Has no effect if {@link #MITIGATE} is off.
     *
     * @param check the check
     * @return the setting
     * @since 1.0.0
     */
    static RookSetting<Boolean> mitigates(RookCheck check) {
        return new Setting<>("MITIGATE", Optional.of(check));
    }

    /**
     * Returns the setting for whether a check may start mitigations of a second or longer. Has no effect if the check
     * may not mitigate, {@link #LASTING_MITIGATIONS} is off or {@code lasting-mitigations-at} is 0 for the check.
     *
     * @param check the check
     * @return the setting
     * @since 1.0.0
     */
    static RookSetting<Boolean> lastingMitigations(RookCheck check) {
        return new Setting<>("LASTING_MITIGATIONS", Optional.of(check));
    }

    /**
     * Returns the setting for the violations a check alerts at.
     *
     * @param check the check
     * @return the setting
     * @since 1.0.0
     */
    static RookSetting<RookThreshold> alert(RookCheck check) {
        return new Setting<>("ALERT", Optional.of(check));
    }

    /**
     * Returns the setting for the punishments of a check. Has no effect if {@link #PUNISH} is off.
     *
     * @param check the check
     * @return the setting
     * @since 1.0.0
     */
    static RookSetting<List<RookPunishmentStep>> punishments(RookCheck check) {
        return new Setting<>("PUNISHMENTS", Optional.of(check));
    }

    /**
     * Returns the name of the setting in this API. It is not the key in the configuration files.
     *
     * @return the name, such as {@code PUNISH}, or {@code ENABLED} for a check
     * @since 1.0.0
     */
    String name();

    /**
     * Returns the check the setting belongs to.
     *
     * @return the check, empty for a server setting
     * @since 1.0.0
     */
    Optional<RookCheck> check();
}
