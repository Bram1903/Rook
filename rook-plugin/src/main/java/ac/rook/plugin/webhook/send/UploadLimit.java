/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.send;

import ac.rook.plugin.text.FileSize;
import ac.rook.plugin.webhook.http.Invite;
import ac.rook.plugin.webhook.http.WebhookTransport;
import lombok.AccessLevel;
import lombok.Getter;

import java.io.IOException;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Consumer;

// the largest file a server's boost level allows, looked up once for the first file
final class UploadLimit {

    // https://docs.discord.com/developers/reference#uploading-files, for a server without boosts
    private static final long UNBOOSTED = 20 * FileSize.MEBIBYTE;
    // https://support.discord.com/hc/en-us/articles/360028038352
    private static final long LEVEL_TWO = 50 * FileSize.MEBIBYTE;
    private static final long LEVEL_THREE = 100 * FileSize.MEBIBYTE;

    private final String webhook;

    @Getter(AccessLevel.PACKAGE)
    private final Optional<Invite> invite;

    private final Consumer<String> log;
    private long bytes;

    UploadLimit(String webhook, Optional<Invite> invite, Consumer<String> log) {
        this.webhook = webhook;
        this.invite = invite;
        this.log = log;
        this.bytes = invite.isEmpty() ? UNBOOSTED : 0;
    }

    long bytes(WebhookTransport transport) throws InterruptedException {
        if (bytes == 0 && invite.isPresent()) {
            OptionalInt level = level(transport, invite.get());
            if (level.isEmpty()) {
                log.accept("Failed to read the invite of webhook " + webhook + ": files above 20 MiB are not sent");
            }
            bytes = ofLevel(level.orElse(0));
        }
        return bytes;
    }

    private static OptionalInt level(WebhookTransport transport, Invite invite) throws InterruptedException {
        try {
            return transport.boostLevel(invite);
        } catch (IOException | RuntimeException _) {
            return OptionalInt.empty();
        }
    }

    private static long ofLevel(int level) {
        return switch (level) {
            case 2 -> LEVEL_TWO;
            case 3 -> LEVEL_THREE;
            default -> UNBOOSTED;
        };
    }
}
