/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.config.reload;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.plugin.config.LoadedConfig;
import ac.rook.plugin.config.RookConfigReader;
import ac.rook.plugin.config.yaml.Setting;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

public final class ConfigReload {

    private final RookConfigReader reader;
    private final ConfigHolder config;
    private final List<ReloadListener> listeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<RookConfig>> users = new CopyOnWriteArrayList<>();
    private final List<ConfigChanges> changes = new CopyOnWriteArrayList<>();
    private final List<UnaryOperator<RookConfig>> overrides = new ArrayList<>(); // the last is applied last
    private RookConfig files;
    private Map<String, Setting> settings;

    public ConfigReload(RookConfigReader reader, ConfigHolder config, Map<String, Setting> settings) {
        this.reader = reader;
        this.config = config;
        this.files = config.current();
        this.settings = settings;
    }

    public void listen(ReloadListener listener) {
        listeners.add(listener);
    }

    // of what the server runs with after each reload and each override, in their order
    public void use(Consumer<RookConfig> user) {
        users.add(user);
    }

    public void listen(ConfigChanges listener) {
        changes.add(listener);
    }

    public List<SettingChange> reload(@Nullable Plugin by) throws IOException {
        RookConfig before;
        RookConfig after;
        List<SettingChange> changed;
        synchronized (this) {
            LoadedConfig read = reader.read();
            changed = SettingChange.between(settings, read.settings());
            settings = read.settings();
            files = read.config();
            before = config.current();
            after = apply();
            listeners.forEach(listener -> listener.reloaded(read, changed));
        }
        changes.forEach(listener -> listener.reloaded(before, after, by));
        return changed;
    }

    public void override(UnaryOperator<RookConfig> override, Plugin by) {
        change(() -> overrides.add(override), by);
    }

    public void endOverride(UnaryOperator<RookConfig> override, Plugin by) {
        change(() -> overrides.remove(override), by);
    }

    private void change(Runnable change, Plugin by) {
        RookConfig before;
        RookConfig after;
        synchronized (this) {
            before = config.current();
            change.run();
            after = apply();
        }
        changes.forEach(listener -> listener.overridden(before, after, by));
    }

    private RookConfig apply() {
        RookConfig applied = files;
        for (UnaryOperator<RookConfig> override : overrides) {
            applied = override.apply(applied);
        }
        config.swap(applied);
        for (Consumer<RookConfig> user : users) {
            user.accept(applied);
        }
        return applied;
    }
}
