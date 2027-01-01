/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.user.pipeline;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record Pipeline(List<PipelineHandler> inbound, List<PipelineHandler> outbound) {
    public static final Pipeline EMPTY = new Pipeline(List.of(), List.of());

    public Pipeline {
        inbound = List.copyOf(inbound);
        outbound = List.copyOf(outbound);
    }

    public boolean sameHandlers(Pipeline other) {
        return handlers().equals(other.handlers());
    }

    private Set<PipelineHandler> handlers() {
        Set<PipelineHandler> all = new HashSet<>(inbound);
        all.addAll(outbound);
        return all;
    }
}
