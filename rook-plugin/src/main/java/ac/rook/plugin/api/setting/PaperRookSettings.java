/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.setting;

import ac.rook.api.RookRegistration;
import ac.rook.api.setting.RookPunishmentStep;
import ac.rook.api.setting.RookSetting;
import ac.rook.api.setting.RookSettings;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.plugin.api.registration.Registrations;
import ac.rook.plugin.config.reload.ConfigReload;
import org.bukkit.plugin.Plugin;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.UnaryOperator;

public final class PaperRookSettings implements RookSettings {

    private final Registrations registrations;
    private final ConfigHolder config;
    private final ConfigReload files;
    private final SettingBindings bindings;

    public PaperRookSettings(
            Registrations registrations, ConfigHolder config, ConfigReload files, SettingBindings bindings) {
        this.registrations = registrations;
        this.config = config;
        this.files = files;
        this.bindings = bindings;
    }

    @Override
    public List<RookSetting<?>> all() {
        return bindings.all();
    }

    @Override
    public <T> T get(RookSetting<T> setting) {
        return bindings.read(config.current(), setting);
    }

    @Override
    public <T> RookRegistration override(Plugin plugin, RookSetting<T> setting, T value) {
        requireValid(Objects.requireNonNull(value, "value"));
        bindings.read(config.current(), setting);
        UnaryOperator<RookConfig> override = read -> bindings.write(read, setting, value);
        return registrations.register(
                plugin, () -> files.override(override, plugin), () -> files.endOverride(override, plugin));
    }

    private void requireValid(Object value) {
        if (value instanceof Integer number && number < 0) {
            throw new IllegalArgumentException(number + " is below 0");
        }
        if (value instanceof List<?> steps) {
            for (Object step : steps) {
                String command = ((RookPunishmentStep) step).command();
                if (!config.current().commands().containsKey(command)) {
                    throw new IllegalArgumentException("No command named " + command + " in checks.yml");
                }
            }
        }
    }

    @Override
    public CompletableFuture<Void> reload(Plugin plugin) {
        Registrations.requireEnabled(plugin);
        return CompletableFuture.runAsync(
                () -> {
                    try {
                        files.reload(plugin);
                    } catch (IOException failure) {
                        throw new CompletionException(failure);
                    }
                },
                task -> Thread.ofVirtual().name("Rook reload").start(task));
    }
}
