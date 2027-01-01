/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.http;

import java.net.URI;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// an invite to a Discord server, whose boost level is public without a login
public record Invite(String code) {

    private static final Pattern WRITTEN = Pattern.compile(
            "(?:(?:https://)?(?:www\\.)?(?:discord\\.gg|discord\\.com/invite|discordapp\\.com/invite)/)?([A-Za-z0-9-]{1,64})/?");

    public static Optional<Invite> of(String text) {
        Matcher written = WRITTEN.matcher(text.strip());
        return written.matches() ? Optional.of(new Invite(written.group(1))) : Optional.empty();
    }

    // https://docs.discord.com/developers/resources/invite#get-invite
    URI uri() {
        return URI.create("https://discord.com/api/v10/invites/" + code);
    }
}
