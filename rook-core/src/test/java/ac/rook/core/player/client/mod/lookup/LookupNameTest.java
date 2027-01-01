/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.lookup;

import ac.rook.core.config.mod.ModKey;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LookupNameTest {

    private static final ModKey SETTINGS = new ModKey(ModKey.Kind.KEYBIND, "bedrockIfy.key.settings");

    private final WorldSession world = new WorldSession(Release.V1_21_11);

    @Test
    void aKeyInSmallCapitalsIsNotKnown() {
        assertThat(sent("7|ʙᴇᴅʀᴏᴄᴋɪꜰʏ.ᴋᴇʏ.ꜱᴇᴛᴛɪɴɢꜱ").knows(SETTINGS)).isFalse();
    }

    @Test
    void aKeyBindingInSmallCapitalsIsKnown() {
        assertThat(sent("7|ɢ").knows(SETTINGS)).isTrue();
        assertThat(sent("7|ɴᴏᴛ ʙᴏᴜɴᴅ").knows(SETTINGS)).isTrue();
    }

    // instead of the empty fallback, by a client that hides which translations it has
    @Test
    void aTranslationShownAsItsKeyIsNotKnown() {
        ModKey freecam = new ModKey(ModKey.Kind.TRANSLATION, "freecam.msg.enabled");

        assertThat(sent("o|freecam.msg.enabled").knows(freecam)).isFalse();
        assertThat(sent("o|").knows(freecam)).isFalse();
        assertThat(sent("o|Freecam enabled").knows(freecam)).isTrue();
    }

    @Test
    void neitherIsOneThatTheTextFieldCutsOff() {
        ModKey placement =
                new ModKey(ModKey.Kind.TRANSLATION, "net.clayborn.accurateblockplacement.togglevanillaplacement");

        assertThat(sent("0|net.clayborn.accurateblockplacement.togglevanill").knows(placement))
                .isFalse();
        assertThat(sent("1a|net.clayborn.accurateblockplacement.togglevanil").knows(placement))
                .isFalse();
        assertThat(sent("0|net").knows(placement)).isTrue();
    }

    @Test
    void anIndexInSmallCapitalsIsRead() {
        assertThat(sent("1ᴋ|").index()).isEqualTo(Integer.parseInt("1k", Character.MAX_RADIX));
    }

    @Test
    void everySmallCapitalIsItsLetter() {
        assertThat(SmallCapitals.toLetters("ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ 1.")).isEqualTo("abcdefghijklmnopqrstuvwxyz 1.");
    }

    private LookupName sent(String name) {
        return LookupName.of(world.session().packet(Play.Serverbound.RENAME_ITEM, rename -> rename.name(name)))
                .orElseThrow();
    }
}
