/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.post;

import ac.rook.plugin.webhook.config.PostConfig;
import ac.rook.plugin.webhook.config.WebhookConfig;
import ac.rook.plugin.webhook.post.combined.ConnectionPost;
import ac.rook.plugin.webhook.post.combined.FlagPost;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ObjIntConsumer;

public final class WebhookPosts {

    private WebhookPosts() {}

    public static List<WebhookPost<?>> of(
            WebhookConfig config,
            Function<PostConfig, Optional<PostSender>> sender,
            ObjIntConsumer<Runnable> later,
            Consumer<Path> deleteRecording) {
        List<WebhookPost<?>> posts = new ArrayList<>();
        sender.apply(config.flags().combined().post())
                .ifPresent(found -> posts.add(new FlagPost(config.flags(), found, later)));
        sender.apply(config.punishments()).ifPresent(found -> posts.add(new PunishmentPost(found)));
        sender.apply(config.connection().post())
                .ifPresent(found -> posts.add(new ConnectionPost(config.connection(), found, later)));
        sender.apply(config.recordings().post())
                .ifPresent(found -> posts.add(new RecordingPost(config.recordings(), found, deleteRecording)));
        return posts;
    }
}
