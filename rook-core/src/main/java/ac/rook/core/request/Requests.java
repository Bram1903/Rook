/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.request;

import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class Requests<R extends PluginRequest> {

    @Getter
    private volatile List<R> all = List.of();

    private int lastId;

    public List<R> active(long nanos) {
        return all.stream().filter(request -> request.active(nanos)).toList();
    }

    public @Nullable R byId(int id) {
        for (R request : all) {
            if (request.id() == id) {
                return request;
            }
        }
        return null;
    }

    public void start(R request, long nanos) {
        request.start(++lastId, nanos);
        List<R> running = new ArrayList<>(active(nanos));
        running.add(request);
        all = List.copyOf(running);
    }

    public void end(R request, long nanos) {
        request.end();
        all = active(nanos);
    }
}
