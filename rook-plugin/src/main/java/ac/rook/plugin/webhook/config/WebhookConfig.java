/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.config;

import ac.rook.core.config.section.ConfigSection;
import ac.rook.core.config.section.MemorySection;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

public record WebhookConfig(
        Map<String, WebhookTarget> webhooks,
        FlagConfig flags,
        PostConfig punishments,
        CombinedConfig connection,
        RecordingPostConfig recordings) {

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_-]+");

    public static final WebhookConfig NONE = read(new MemorySection(Map.of()));

    public static WebhookConfig read(ConfigSection file) {
        WebhookConfig read = new WebhookConfig(
                webhooks(file),
                FlagConfig.read(file.section("flags")),
                PostConfig.read(file.section("punishments"), PostConfig.PUNISHMENTS),
                CombinedConfig.read(file.section("connection"), "limit", CombinedConfig.CONNECTION),
                RecordingPostConfig.read(file.section("recordings")));
        read.check(file, "flags", read.flags().combined().post());
        read.check(file, "punishments", read.punishments());
        read.check(file, "connection", read.connection().post());
        read.check(file, "recordings", read.recordings().post());
        return read;
    }

    private static Map<String, WebhookTarget> webhooks(ConfigSection file) {
        ConfigSection byName = file.section("webhooks");
        Map<String, WebhookTarget> webhooks = new LinkedHashMap<>();
        for (String name : byName.names()) {
            WebhookTarget target = WebhookTarget.read(byName.section(name), name);
            if (NAME.matcher(name).matches()) {
                webhooks.put(name, target);
            } else {
                byName.report(name, "the name may only contain letters, digits, - and _");
            }
        }
        return webhooks;
    }

    private void check(ConfigSection file, String key, PostConfig post) {
        if (post.webhook().isEmpty()) {
            return;
        }
        WebhookTarget target = webhooks.get(post.webhook());
        if (target == null) {
            file.report(key + ".webhook", "no webhook named " + post.webhook());
        } else if (target.address().isEmpty()) {
            file.report(key + ".webhook", "webhook " + post.webhook() + " has no url");
        }
    }
}
