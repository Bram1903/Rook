/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.config.yaml;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class MissingKeysTest {

    private static final ShippedFile SHIPPED = new ShippedFile("config.yml", """
            # Rook

            # The version.
            version: 1

            # Fair play.
            latency:
              # Cancels late hits.
              mitigate: true
              # In milliseconds.
              max-ping: 500

            # Clicks a second.
            clicks:
              left: 40
              # Bursts.
              bursts:
                left: 6

            debug: false
            """, Set.of(), Set.of(), Set.of());

    private final List<String> problems = new ArrayList<>();

    @TempDir
    Path folder;

    private Path file;

    @BeforeEach
    void place() {
        file = folder.resolve("config.yml");
    }

    @Test
    void aMissingKeyIsAddedWithItsCommentAndTheAdminsLinesStay() throws IOException {
        Files.writeString(file, """
                # Rook

                # My server, do not touch
                clicks:
                    left:   12 # low on purpose
                    # bursts are off here

                latency:
                    # check with Sam first
                    mitigate: "yes"
                # the end
                """);

        new YamlLoader(folder, problems::add).load(SHIPPED);

        assertThat(file).hasContent("""
                # Rook

                # The version.
                version: 1

                # My server, do not touch
                clicks:
                    left:   12 # low on purpose
                    # Bursts.
                    bursts:
                      left: 6
                    # bursts are off here

                debug: false

                latency:
                    # check with Sam first
                    mitigate: "yes"
                    # In milliseconds.
                    max-ping: 500
                # the end
                """);
        assertThat(problems).isEmpty();
    }

    @Test
    void aFileWithEveryKeyIsNotWritten() throws IOException {
        String written = SHIPPED.text().replace("\n", "\r\n").replace("40", "8");
        Files.writeString(file, written);

        new YamlLoader(folder, problems::add).load(SHIPPED);

        assertThat(Files.readString(file)).isEqualTo(written);
    }

    @Test
    void aFileOfAnotherVersionIsRead() throws IOException {
        Files.writeString(file, "version: 2\nclicks:\n  bursts:\n    left: 9\n");

        assertThat(new YamlLoader(folder, problems::add).load(SHIPPED).value("clicks.bursts.left"))
                .isEqualTo(9);
    }

    @Test
    void anEmptyFileAndAnEmptySectionGetTheirKeys() throws IOException {
        Files.writeString(file, "latency:\nclicks: { left: 3 }\n");
        assertThat(new YamlLoader(folder, problems::add).load(SHIPPED).value("latency.max-ping"))
                .isEqualTo(500);

        Files.writeString(file, "");
        assertThat(new YamlLoader(folder, problems::add).load(SHIPPED).value("clicks.bursts.left"))
                .isEqualTo(6);
        assertThat(problems).isEmpty();
    }
}
