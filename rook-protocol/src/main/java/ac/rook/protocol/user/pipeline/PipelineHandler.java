/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.user.pipeline;

import org.jspecify.annotations.Nullable;

public record PipelineHandler(
        String name, String className, @Nullable String plugin, boolean rookProtocol) {}
