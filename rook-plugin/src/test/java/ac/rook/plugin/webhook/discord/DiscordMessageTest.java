/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.discord;

import ac.rook.core.config.message.Message;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DiscordMessageTest {

    @Test
    void aPlayersNameNeitherPingsNorChangesTheText() {
        DiscordText text = new DiscordText(placeholder -> placeholder).put("player", "@everyone <@&1> **a_b** [x](y)");

        String line = text.markdown(Message.of("**Player** <rk_player>"));
        JsonObject message = json(DiscordMessage.titled("Alert").lines(List.of(line)));

        assertThat(line).isEqualTo("**Player** \\@everyone \\<\\@&1\\> \\*\\*a\\_b\\*\\* \\[x\\]\\(y\\)");
        assertThat(message.toString()).doesNotContain("<@&");
        JsonObject mentions = message.getAsJsonObject("allowed_mentions");
        assertThat(mentions.getAsJsonArray("parse")).isEmpty();
        assertThat(mentions.getAsJsonArray("roles")).isEmpty();
    }

    @Test
    void onlyTheConfiguredRolesArePinged() {
        JsonObject message = json(DiscordMessage.titled("Alert").ping(List.of("12", "34")));

        assertThat(content(message, 0)).isEqualTo("<@&12> <@&34>");
        assertThat(message.getAsJsonObject("allowed_mentions").getAsJsonArray("roles"))
                .extracting(role -> role.getAsString())
                .containsExactly("12", "34");
    }

    @Test
    void textsAreCutToDiscordsSizes() {
        JsonArray parts = box(DiscordMessage.titled("a".repeat(300))
                .lines(List.of("b".repeat(5000)))
                .footer("c".repeat(3000)));

        String text = parts.get(0).getAsJsonObject().get("content").getAsString();
        String below = parts.get(2).getAsJsonObject().get("content").getAsString();
        assertThat(text).startsWith("### a").contains("a…\nb").endsWith("b…");
        assertThat(below).startsWith("-# c").contains("c… · <t:");
        assertThat(text.length() + below.length()).isEqualTo(4000);
    }

    @Test
    void aFileIsShownInItsPostAndExplainedInTheOneWithoutIt() {
        DiscordPost post = DiscordMessage.titled("Recording")
                .picture("https://example.com/head")
                .file(Path.of("steve.rook"), "Too large")
                .post();

        assertThat(post.json()).contains("\"attachment://steve.rook\"").doesNotContain("Too large");
        assertThat(post.withoutFile().json()).contains("Too large").doesNotContain("attachment://");
    }

    @Test
    void cutsTheTextInPlaceOfAFile() {
        DiscordPost post = DiscordMessage.titled("Recording")
                .lines(List.of("Steve"))
                .file(Path.of("steve.rook"), "a".repeat(5000))
                .post();

        JsonArray parts = box(JsonParser.parseString(post.withoutFile().json()).getAsJsonObject());
        assertThat(parts.get(0).getAsJsonObject().get("content").getAsString()).isEqualTo("### Recording\nSteve");
        assertThat(parts.get(1).getAsJsonObject().get("content").getAsString()).isEqualTo("a".repeat(1023) + "…");
    }

    @Test
    void aCutSplitsNeitherAnEmojiNorAnEscape() {
        assertThat(DiscordText.cut("ab😀cd", 4)).isEqualTo("ab…");
        assertThat(DiscordText.cut("ab\\*cd", 4)).isEqualTo("ab…");
        assertThat(DiscordText.cut("a\\\\bcd", 4)).isEqualTo("a\\\\…");
    }

    @Test
    void aLineWithNothingToShowIsLeftOut() {
        DiscordText text = new DiscordText(placeholder -> placeholder)
                .put("player", "Steve")
                .put("details", "");

        assertThat(text.lines(List.of(
                        Message.of("**Player** <rk_player>"),
                        Message.of(""),
                        Message.of("**Details** <rk_details>"),
                        Message.of("Staff only"))))
                .containsExactly("**Player** Steve", "", "Staff only");
    }

    @Test
    void anyTextIsValidJson() {
        String odd = "\"\\\n\t\u0001 é 😀 \ud83d";

        assertThat(content(json(DiscordMessage.titled("").lines(List.of(odd))), -1))
                .isEqualTo(odd);
    }

    private static JsonArray box(DiscordMessage message) {
        return box(json(message));
    }

    private static JsonArray box(JsonObject message) {
        return message.getAsJsonArray("components").get(0).getAsJsonObject().getAsJsonArray("components");
    }

    // of the part above the box, or of the first in it for one before that
    private static String content(JsonObject message, int above) {
        JsonObject first = message.getAsJsonArray("components").get(0).getAsJsonObject();
        JsonObject part =
                above == 0 ? first : first.getAsJsonArray("components").get(0).getAsJsonObject();
        return part.get("content").getAsString();
    }

    private static JsonObject json(DiscordMessage message) {
        return JsonParser.parseString(message.post().json()).getAsJsonObject();
    }
}
