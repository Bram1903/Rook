/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.player;

import io.netty.channel.Channel;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.channel.local.LocalChannel;
import io.netty.channel.local.LocalServerChannel;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PlayerChannelTest {

    @Test
    void onlyAConnectionTheServerAcceptedHasAClient() {
        Channel made = new EmbeddedChannel(new ChannelInboundHandlerAdapter());

        assertThat(PlayerChannel.isAccepted(null)).isFalse();
        assertThat(PlayerChannel.isAccepted(made)).isFalse();
        assertThat(PlayerChannel.isAccepted(new Accepted())).isTrue();
    }

    private static final class Accepted extends LocalChannel {

        private Accepted() {
            super(new LocalServerChannel(), new LocalChannel());
        }
    }
}
