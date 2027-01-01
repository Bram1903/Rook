/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.post.combined;

import ac.rook.api.user.RookUser;
import ac.rook.api.user.event.RookUserEvent;
import ac.rook.plugin.staff.alert.combine.CombineBuffer;
import ac.rook.plugin.webhook.config.CombinedConfig;
import ac.rook.plugin.webhook.discord.DiscordText;
import ac.rook.plugin.webhook.post.PostSender;
import ac.rook.plugin.webhook.post.WebhookPost;

import java.util.Optional;
import java.util.function.ObjIntConsumer;
import java.util.stream.Collectors;

abstract class CombinedPost<E extends RookUserEvent> extends WebhookPost<E> {

    private static final int MAX_LINES = 20;

    private final CombinedConfig config;
    private final PostSender sender;
    private final CombineBuffer<PlayerLines> pending;

    CombinedPost(Class<E> event, CombinedConfig config, PostSender sender, ObjIntConsumer<Runnable> later) {
        super(event);
        this.config = config;
        this.sender = sender;
        this.pending = new CombineBuffer<>((before, latest) -> latest.after(before), this::send, later);
    }

    // empty where the event is not posted
    protected abstract Optional<PostLine> line(E event);

    protected abstract String linesName();

    protected abstract String countName();

    @Override
    protected final void on(E event) {
        line(event)
                .ifPresent(line -> pending.add(
                        event.user().uuid(), PlayerLines.of(event.user(), line), config.combineSeconds() * 1000));
    }

    @Override
    public final void flush() {
        pending.flush();
    }

    private void send(PlayerLines lines) {
        DiscordText text = sender.text(lines.user())
                .put(countName(), Integer.toString(lines.count()))
                .putMarkdown(linesName(), written(lines));
        sender.sendAlert(sender.message(lines.user(), text));
    }

    private String written(PlayerLines lines) {
        String written = lines.lines().stream()
                .limit(MAX_LINES)
                .map(line -> written(lines.user(), line))
                .collect(Collectors.joining("\n"));
        int more = lines.lines().size() - MAX_LINES;
        return more > 0 ? written + "\n" + more(lines.user(), more) : written;
    }

    private String more(RookUser user, int count) {
        return sender.line(user).put("count", Integer.toString(count)).markdown(config.more());
    }

    private String written(RookUser user, PostLine line) {
        DiscordText text = sender.line(user).put(countName(), Integer.toString(line.count()));
        line.values().forEach(text::put);
        return text.markdown(config.line());
    }
}
