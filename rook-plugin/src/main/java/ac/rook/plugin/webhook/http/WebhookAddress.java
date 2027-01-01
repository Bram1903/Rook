/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.http;

import lombok.AccessLevel;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// anyone with the address can post to it, so it is never shown
public final class WebhookAddress {

    private static final Set<String> HOSTS =
            Set.of("discord.com", "canary.discord.com", "ptb.discord.com", "discordapp.com");
    private static final int HTTPS_PORT = 443;
    private static final Pattern PATH = Pattern.compile("/api(?:/v\\d+)?/webhooks/(\\d{1,20}/[A-Za-z0-9_-]+)/?");
    private static final Pattern THREAD = Pattern.compile("thread_id=\\d{1,20}");
    private static final Pattern SECRET = Pattern.compile("webhooks/+\\d\\S*", Pattern.CASE_INSENSITIVE);

    @Getter(AccessLevel.PACKAGE)
    private final URI uri;

    private WebhookAddress(URI uri) {
        this.uri = uri;
    }

    public static Optional<WebhookAddress> of(String text) {
        URI written;
        try {
            written = new URI(text.strip());
        } catch (URISyntaxException invalid) {
            return Optional.empty();
        }
        Matcher path = PATH.matcher(written.getRawPath() == null ? "" : written.getRawPath());
        if (!ofDiscord(written) || !path.matches()) {
            return Optional.empty();
        }
        String thread = thread(written.getRawQuery());
        return Optional.of(new WebhookAddress(URI.create(
                "https://discord.com/api/v10/webhooks/" + path.group(1) + "?wait=true&with_components=true" + thread)));
    }

    // a text for the console or staff, without any address in it
    public static String hidden(String text) {
        return SECRET.matcher(text).replaceAll("webhooks/…");
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof WebhookAddress address && uri.equals(address.uri);
    }

    @Override
    public int hashCode() {
        return uri.hashCode();
    }

    @Override
    public String toString() {
        return "a Discord webhook";
    }

    private static boolean ofDiscord(URI written) {
        return "https".equalsIgnoreCase(written.getScheme())
                && written.getHost() != null
                && HOSTS.contains(written.getHost().toLowerCase(Locale.ROOT))
                && written.getRawUserInfo() == null
                && (written.getPort() == -1 || written.getPort() == HTTPS_PORT);
    }

    private static String thread(@Nullable String query) {
        return query != null && THREAD.matcher(query).matches() ? "&" + query : "";
    }
}
