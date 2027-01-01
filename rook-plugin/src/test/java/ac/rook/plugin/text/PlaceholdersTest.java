/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.text;

import ac.rook.core.config.message.Message;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class PlaceholdersTest {

    @ParameterizedTest
    @ValueSource(
            strings = {
                "<red>Steve",
                "<click:run_command:'/op Steve'>Steve",
                "</mark><off>Steve",
                "<rk_callsign>",
                "Steve\\",
                "'>Steve"
            })
    void aNameIsShownAsItIsAndNoTagInItDoesAnything(String name) {
        Message line = Message.of("<rk_player><red> failed");

        assertThat(Placeholders.message(line, "player", name))
                .isEqualTo(Component.text(name).append(Component.text(" failed", NamedTextColor.RED)));
    }

    @Test
    void theColoursAndTheNameRookUsesAreFilledInAnyLine() {
        assertThat(Placeholders.message(Message.of("<off><rk_callsign>")))
                .isEqualTo(Component.text("Rook", TextColor.color(0xFB7185)));
    }
}
