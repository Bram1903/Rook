/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.paper.injector;

import ac.rook.protocol.netty.ChannelInjector;
import net.kyori.adventure.key.Key;

public final class PaperInjector {
    private static final Key CHANNELS = Key.key("rook", "channels");

    private final ChannelListenerHolder holder;
    private final ChannelInjector channels;
    private final ChannelListenerProxy proxy;

    public PaperInjector(ChannelListenerHolder holder, ChannelInjector channels) {
        this.holder = holder;
        this.channels = channels;
        this.proxy = new ChannelListenerProxy(channels);
    }

    public void inject() {
        holder.add(CHANNELS, proxy);
    }

    public void uninject() {
        holder.remove(CHANNELS);
        channels.uninjectAll();
    }
}
