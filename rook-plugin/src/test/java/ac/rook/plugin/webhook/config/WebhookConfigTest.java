/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.config;

import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.plugin.config.LoadedConfig;
import ac.rook.plugin.config.RookConfigReader;
import ac.rook.plugin.config.reload.ConfigReload;
import ac.rook.plugin.config.reload.SettingChange;
import ac.rook.plugin.webhook.FakeTransport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WebhookConfigTest {

    private static final CheckRegistry REGISTRY = new CheckRegistry(List.of());

    private final List<String> problems = new ArrayList<>();

    @TempDir
    Path folder;

    @Test
    void theShippedFileHasTheDefaults() throws Exception {
        WebhookConfig shipped = read().webhooks();

        assertThat(shipped.webhooks()).containsOnlyKeys("staff");
        assertThat(shipped.flags()).isEqualTo(WebhookConfig.NONE.flags());
        assertThat(shipped.punishments()).isEqualTo(WebhookConfig.NONE.punishments());
        assertThat(shipped.connection()).isEqualTo(WebhookConfig.NONE.connection());
        assertThat(shipped.recordings()).isEqualTo(WebhookConfig.NONE.recordings());
        assertThat(problems).isEmpty();
    }

    @Test
    void anAdminsWebhookGetsNoKeyAndTheirFileTheMissingOnes() throws Exception {
        write("""
                version: 1
                webhooks:
                  logs:
                    url: "%s"
                flags:
                  webhook: logs
                """.formatted(FakeTransport.URL));

        WebhookConfig config = read().webhooks();

        assertThat(config.webhooks()).containsOnlyKeys("logs");
        assertThat(config.webhooks().get("logs").address()).isPresent();
        assertThat(config.flags().combined().post().webhook()).isEqualTo("logs");
        assertThat(Files.readString(folder.resolve("webhooks.yml")))
                .contains("combine-seconds: 15", "punishments:")
                .doesNotContain("staff");
        assertThat(problems).allSatisfy(WebhookConfigTest::hidesTheAddress);
    }

    @Test
    void wrongValuesAreReportedWithoutAnyAddress() throws Exception {
        write("""
                version: 1
                webhooks:
                  staff:
                    url: "%1$sX?wait=no way"
                    username: "Discord staff"
                    avatar: "http://example.com/a.png"
                  empty:
                    url: ""
                flags:
                  webhook: "%1$s"
                  colour: red
                  ping: [ "%1$s" ]
                  title: "<rk_word>"
                punishments:
                  webhook: empty
                "%1$s": 1
                """.formatted(FakeTransport.URL));

        WebhookConfig config = read().webhooks();

        assertThat(config.webhooks().get("staff").address()).isEmpty();
        assertThat(config.webhooks().get("staff").username()).isEqualTo("Rook");
        assertThat(config.flags().combined().post().colour()).isEqualTo(0xE0A43E);
        assertThat(problems)
                .anyMatch(problem -> problem.contains("webhooks.staff.url"))
                .anyMatch(problem -> problem.contains("webhooks.staff.username"))
                .anyMatch(problem -> problem.contains("webhooks.staff.avatar"))
                .anyMatch(problem -> problem.contains("flags.webhook"))
                .anyMatch(problem -> problem.contains("flags.colour"))
                .anyMatch(problem -> problem.contains("flags.ping"))
                .anyMatch(problem -> problem.contains("rk_word"))
                .anyMatch(problem -> problem.contains("webhook empty has no url"))
                .allSatisfy(WebhookConfigTest::hidesTheAddress);
    }

    @Test
    void aFileThatIsNoYamlIsReportedByItsLineOnly() throws Exception {
        write("version: 1\nwebhooks:\n  staff:\n    url: \"" + FakeTransport.URL + "\n");
        assertUnreadable();

        write("version: 1\nwebhooks:\n  staff:\n    url: " + FakeTransport.URL + ": x\n");
        assertUnreadable();

        write("version: 1\nwebhooks:\n  staff: { url: " + FakeTransport.URL + " ] }\n");
        assertUnreadable();
    }

    @Test
    void aReloadShowsThatTheUrlChangedAndNotToWhat() throws Exception {
        LoadedConfig files = read();
        RookConfigReader reader = new RookConfigReader(folder, REGISTRY, problems::add);
        ConfigReload reload = new ConfigReload(reader, new ConfigHolder(files.config()), files.settings());
        Path file = folder.resolve("webhooks.yml");
        Files.writeString(file, Files.readString(file).replaceFirst("url: \"\"", "url: \"" + FakeTransport.URL + "\""));

        List<SettingChange> changes = reload.reload(null);

        assertThat(changes).singleElement().satisfies(change -> {
            assertThat(change.key()).isEqualTo("webhooks.staff.url");
            assertThat(change.secret()).isTrue();
            hidesTheAddress(change.toString());
        });
    }

    private void assertUnreadable() {
        assertThatThrownBy(this::read)
                .isInstanceOf(IOException.class)
                .hasNoCause()
                .satisfies(failure -> assertThat(failure.getMessage()).startsWith("webhooks.yml: line "))
                .satisfies(failure -> hidesTheAddress(failure.toString()));
    }

    private static void hidesTheAddress(String text) {
        assertThat(text).doesNotContain("1234", "made-up-token");
    }

    private LoadedConfig read() throws IOException {
        return new RookConfigReader(folder, REGISTRY, problems::add).read();
    }

    private void write(String webhooks) throws IOException {
        Files.writeString(folder.resolve("webhooks.yml"), webhooks);
    }
}
