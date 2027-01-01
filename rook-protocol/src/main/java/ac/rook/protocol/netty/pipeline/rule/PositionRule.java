/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.pipeline.rule;

import java.util.List;

public final class PositionRule {
    private final String name;
    private final List<String> outer;
    private final List<String> ahead;
    private final boolean atServer;

    PositionRule(String name, List<String> outer, List<String> ahead, boolean atServer) {
        this.name = name;
        this.outer = outer;
        this.ahead = ahead;
        this.atServer = atServer;
    }

    public String name() {
        return name;
    }

    public boolean outer(String name) {
        return outer.contains(name);
    }

    // the names of PacketEvents start the same in every plugin that shades it
    public boolean aheadOf(String name) {
        for (int index = 0; index < ahead.size(); index++) {
            if (name.startsWith(ahead.get(index))) {
                return true;
            }
        }
        return false;
    }

    public boolean atServer() {
        return atServer;
    }
}
