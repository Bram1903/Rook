/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.nbt;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.nbt.tag.ListTag;
import ac.rook.protocol.nbt.tag.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TagCodecTest {

    private static final byte LIST = 9;

    // ListTag.loadList reads the type of an empty list and never uses it
    @ParameterizedTest
    @ValueSource(bytes = {0, 1, 13, 99, -1})
    void anEmptyListOfAnyTypeIsRead(byte type) {
        TagCodec<Tag> codec = new TagCodec<>(Tag.class, new NbtFormat(36, true), NbtLimits.PACKET);
        Buffer buffer = Buffer.wrap(new byte[] {LIST, type, 0, 0, 0, 0});

        assertThat(codec.skip(buffer, 0, buffer.length())).isEqualTo(buffer.length());
        assertThat(codec.decode(buffer, 0)).isEqualTo(new ListTag(List.of()));
    }
}
