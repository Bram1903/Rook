/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.pipeline.snapshot;

import ac.rook.protocol.netty.pipeline.lookup.HandlerVisitor;
import io.netty.channel.ChannelHandlerContext;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

@SuppressWarnings("ReferenceEquality")
final class HandlerOrder implements HandlerVisitor {
    private static final int FIRST_SIZE = 32;

    private @Nullable ChannelHandlerContext[] seen = new ChannelHandlerContext[FIRST_SIZE];
    private int seenCount;
    private int index;
    private boolean changed;

    void start() {
        index = 0;
        changed = false;
    }

    @Override
    public void visit(ChannelHandlerContext context) {
        if (index < seenCount && seen[index] == context) {
            index++;
            return;
        }
        changed = true;
        if (index == seen.length) {
            seen = Arrays.copyOf(seen, 2 * seen.length);
        }
        seen[index++] = context;
    }

    boolean finish() {
        boolean differs = changed || index != seenCount;
        Arrays.fill(seen, index, Math.max(index, seenCount), null);
        seenCount = index;
        return differs;
    }
}
