/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.config;

import ac.rook.core.config.RookConfig;
import ac.rook.plugin.config.yaml.Setting;
import ac.rook.plugin.storage.config.StorageConfig;
import ac.rook.plugin.update.UpdateConfig;
import ac.rook.plugin.webhook.config.WebhookConfig;

import java.util.Map;

public record LoadedConfig(
        RookConfig config,
        WebhookConfig webhooks,
        StorageConfig storage,
        UpdateConfig updates,
        Map<String, Setting> settings) {}
