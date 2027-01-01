/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.post.combined;

import ac.rook.api.alert.event.RookConnectionAlertEvent;
import ac.rook.plugin.webhook.config.CombinedConfig;
import ac.rook.plugin.webhook.post.PostSender;

import java.util.Map;
import java.util.Optional;
import java.util.function.ObjIntConsumer;

public final class ConnectionPost extends CombinedPost<RookConnectionAlertEvent> {

    public ConnectionPost(CombinedConfig config, PostSender sender, ObjIntConsumer<Runnable> later) {
        super(RookConnectionAlertEvent.class, config, sender, later);
    }

    @Override
    protected Optional<PostLine> line(RookConnectionAlertEvent event) {
        return Optional.of(new PostLine(
                event.limitName() + " " + event.actionName(),
                event.count(),
                Map.of("limit", event.limitName(), "action", event.actionName(), "details", event.details())));
    }

    @Override
    protected String linesName() {
        return "limits";
    }

    @Override
    protected String countName() {
        return "count";
    }
}
