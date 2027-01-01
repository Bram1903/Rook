/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.post.combined;

import ac.rook.api.check.RookCheck;
import ac.rook.plugin.api.alert.event.PaperCheckAlertEvent;
import ac.rook.plugin.webhook.config.FlagConfig;
import ac.rook.plugin.webhook.post.CheckText;
import ac.rook.plugin.webhook.post.PostSender;

import java.util.Map;
import java.util.Optional;
import java.util.function.ObjIntConsumer;

public final class FlagPost extends CombinedPost<PaperCheckAlertEvent> {

    private final FlagConfig config;

    public FlagPost(FlagConfig config, PostSender sender, ObjIntConsumer<Runnable> later) {
        super(PaperCheckAlertEvent.class, config.combined(), sender, later);
        this.config = config;
    }

    @Override
    protected Optional<PostLine> line(PaperCheckAlertEvent event) {
        RookCheck check = event.check();
        if (event.familyViolations() < config.fromLevel() || (config.onlyPunishable() && !check.punishes())) {
            return Optional.empty();
        }
        return Optional.of(new PostLine(
                event.name() + " " + event.reason(),
                event.count(),
                Map.of(
                        "check", event.name(),
                        "category", CheckText.category(check),
                        "level", Integer.toString(event.violations()),
                        "details", CheckText.details(event.reason(), event.details()))));
    }

    @Override
    protected String linesName() {
        return "checks";
    }

    @Override
    protected String countName() {
        return "flags";
    }
}
