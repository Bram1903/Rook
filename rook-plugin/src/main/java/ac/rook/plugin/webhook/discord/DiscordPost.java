/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.discord;

import java.nio.file.Path;
import java.util.Optional;

public record DiscordPost(String json, Optional<Path> file, String jsonWithoutFile) {

    public DiscordPost withoutFile() {
        return new DiscordPost(jsonWithoutFile, Optional.empty(), jsonWithoutFile);
    }

    public DiscordPost current(long maxBytes) {
        return file.map(sent -> sent.toFile().length())
                        .filter(bytes -> bytes == 0 || bytes > maxBytes)
                        .isPresent()
                ? withoutFile()
                : this;
    }
}
