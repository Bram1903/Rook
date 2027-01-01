/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.diagnostics.lag;

import ac.rook.plugin.player.PlayerChannel;
import io.netty.channel.Channel;
import io.netty.channel.ChannelPipeline;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.function.Function;

public final class DebugLag {

    private final Function<Player, @Nullable Channel> channels;

    public DebugLag(Function<Player, @Nullable Channel> channels) {
        this.channels = channels;
    }

    // RookProtocol has no access to the channel of a user, so it is read from the server
    public static DebugLag onPaper() {
        return new DebugLag(PlayerChannel::of);
    }

    public Optional<Lag> of(Player player) {
        Channel channel = channels.apply(player);
        LagHandler handler = channel == null ? null : channel.pipeline().get(LagHandler.class);
        return handler == null ? Optional.empty() : Optional.ofNullable(handler.lag());
    }

    public void set(Player player, Lag lag) {
        Channel channel = channels.apply(player);
        if (channel != null) {
            channel.eventLoop().execute(() -> handler(channel.pipeline()).lag(lag));
        }
    }

    public void remove(Player player) {
        Channel channel = channels.apply(player);
        if (channel == null) {
            return;
        }
        channel.eventLoop().execute(() -> {
            LagHandler handler = channel.pipeline().get(LagHandler.class);
            if (handler != null) {
                handler.off();
            }
        });
    }

    private static LagHandler handler(ChannelPipeline pipeline) {
        LagHandler handler = pipeline.get(LagHandler.class);
        if (handler == null) {
            handler = new LagHandler();
            pipeline.addFirst(LagHandler.NAME, handler);
        }
        return handler;
    }

    public record Lag(int milliseconds, int jitter) {}
}
