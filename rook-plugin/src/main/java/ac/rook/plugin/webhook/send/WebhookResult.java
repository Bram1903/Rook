/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.send;

public record WebhookResult(boolean sent, boolean withFile, String cause) {

    static WebhookResult sent(boolean withFile) {
        return new WebhookResult(true, withFile, "");
    }

    public static WebhookResult failed(String cause) {
        return new WebhookResult(false, false, cause);
    }
}
