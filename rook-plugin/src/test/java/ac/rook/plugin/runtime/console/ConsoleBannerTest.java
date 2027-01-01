/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.runtime.console;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ConsoleBannerTest {

    @Test
    void theLinesStandInOneColumnBesideTheMiddleOfTheDrawing() {
        ConsoleBanner banner = new ConsoleBanner("1.0.412 (ac4def4)")
                .line("API", "1.0.0-SNAPSHOT")
                .line("Author", "Bram");

        List<String> lines = PlainTextComponentSerializer.plainText()
                .serialize(banner.text())
                .lines()
                .toList();

        assertThat(lines).hasSize(11);
        assertThat(lines.getFirst()).isEmpty();
        assertThat(lines.subList(4, 8).stream().map(line -> line.substring(26)))
                .containsExactly("Rook 1.0.412 (ac4def4)", "API:    1.0.0-SNAPSHOT", "Author: Bram", "https://rook.ac");
    }
}
