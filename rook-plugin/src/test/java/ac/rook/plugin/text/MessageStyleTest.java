/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.text;

import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.mitigation.limit.Limit;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class MessageStyleTest {

    private static final int MAX_DESCRIPTION_LENGTH = 50;
    private static final int MAX_MESSAGE_LENGTH = 80;
    private static final Pattern TAG = Pattern.compile("<[^<>]*>");
    private static final Pattern UNWANTED = Pattern.compile(
            "[;\u2013\u2014]|"
                    + "\\b(acted|answer\\w*|claim\\w*|settle\\w*|surely|honest\\w*|told|kept|held|owed|verdict|judg\\w*|refuse\\w*|probe|sandwich\\w*|foreign)\\b",
            Pattern.CASE_INSENSITIVE);

    @Test
    void descriptionsAreShort() {
        List<String> descriptions = Stream.concat(
                        CheckRegistry.standard().checks().stream()
                                .flatMap(check -> check.infos().stream())
                                .map(CheckInfo::description),
                        Stream.of(Limit.values()).map(Limit::description))
                .toList();

        assertThat(descriptions)
                .allMatch(text -> text.length() <= MAX_DESCRIPTION_LENGTH)
                .noneMatch(text -> UNWANTED.matcher(text).find());
    }

    @Test
    void messagesAreShort() throws IOException {
        assertThat(messages())
                .hasSizeGreaterThan(100)
                .allMatch(text -> text.length() <= MAX_MESSAGE_LENGTH)
                .noneMatch(text -> UNWANTED.matcher(text).find());
    }

    private static List<String> messages() throws IOException {
        try (InputStream shipped = MessageStyleTest.class.getResourceAsStream("/messages.yml")) {
            return new String(shipped.readAllBytes(), StandardCharsets.UTF_8)
                    .lines()
                    .filter(line -> !line.isBlank() && !line.strip().startsWith("#"))
                    .map(line ->
                            TAG.matcher(line.substring(line.indexOf(':') + 1)).replaceAll(""))
                    .toList();
        }
    }
}
