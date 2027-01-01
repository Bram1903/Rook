/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.config;

import ac.rook.core.RookLogger;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.RookConfig;
import ac.rook.plugin.config.yaml.Setting;
import ac.rook.plugin.config.yaml.YamlFile;
import ac.rook.plugin.config.yaml.YamlLoader;
import ac.rook.plugin.storage.config.StorageConfig;
import ac.rook.plugin.update.UpdateConfig;
import ac.rook.plugin.webhook.config.WebhookConfig;
import ac.rook.plugin.webhook.http.WebhookAddress;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public final class RookConfigReader {

    // a config that cannot be read says nothing of whom to punish and when to delete recordings, so neither happens
    private static final Map<String, String> UNREADABLE = Map.of(
            "checks.punish", "false",
            "recordings.delete-after-days", "0",
            "recordings.max-size-mb", "0");

    private final CheckRegistry registry;
    private final YamlLoader loader;

    public RookConfigReader(Path folder, CheckRegistry registry, Consumer<String> problems) {
        this.registry = registry;
        this.loader = new YamlLoader(folder, problem -> problems.accept(WebhookAddress.hidden(problem)));
    }

    public LoadedConfig read() throws IOException {
        YamlFile config = load("config.yml");
        YamlFile checks = load("checks.yml");
        YamlFile messages = load("messages.yml");
        YamlFile webhooks = load("webhooks.yml");
        YamlFile storage = load("storage.yml");
        YamlFile mods = load("mods.yml");
        RookConfig read = RookConfig.read(config.root(), checks.root(), messages.root(), mods.root(), registry);
        WebhookConfig readWebhooks = WebhookConfig.read(webhooks.root());
        StorageConfig stored = StorageConfig.read(storage.root(), Environment.OF_PROCESS);
        UpdateConfig updates = UpdateConfig.read(config.root().section("updates"));

        Map<String, Setting> settings = new LinkedHashMap<>();
        for (YamlFile file : List.of(config, checks, messages, webhooks, storage, mods)) {
            file.reportUnknown();
            settings.putAll(file.settings());
        }
        return new LoadedConfig(read, readWebhooks, stored, updates, settings);
    }

    public LoadedConfig readOrDefaults() {
        try {
            return read();
        } catch (IOException failure) {
            RookLogger.LOG.warn("Failed to read the config: {}", failure.getMessage());
            return new LoadedConfig(
                    RookConfig.of(registry, UNREADABLE), WebhookConfig.NONE, readStorage(), UpdateConfig.OFF, Map.of());
        }
    }

    // a mistake in another file is no reason to store nothing
    private StorageConfig readStorage() {
        try {
            return StorageConfig.read(load("storage.yml").root(), Environment.OF_PROCESS);
        } catch (IOException failure) {
            return StorageConfig.UNREADABLE;
        }
    }

    private YamlFile load(String name) throws IOException {
        return loader.load(ShippedFiles.read(name));
    }
}
