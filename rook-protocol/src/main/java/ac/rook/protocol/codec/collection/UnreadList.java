/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.collection;

import ac.rook.protocol.codec.Buffer;
import org.jspecify.annotations.Nullable;

import java.util.AbstractList;
import java.util.List;

// a list as it was sent, read once somebody takes an element: most readers want its size or the bytes back
public final class UnreadList<T> extends AbstractList<T> {
    private final UnreadListCodec<T> codec;
    private final Buffer sent;
    private final int size;
    private @Nullable List<T> read;

    UnreadList(UnreadListCodec<T> codec, Buffer sent, int size) {
        this.codec = codec;
        this.sent = sent;
        this.size = size;
    }

    // elements are immutable, so two threads that both read it get the same
    @Override
    public T get(int index) {
        List<T> elements = read;
        if (elements == null) {
            elements = codec.read(sent);
            read = elements;
        }
        return elements.get(index);
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof UnreadList<?> unread && sameBytes(unread) || super.equals(other);
    }

    @Override
    public int hashCode() {
        return super.hashCode();
    }

    // the bytes it came in, for the codec that read it
    @Nullable
    Buffer sentBy(UnreadListCodec<T> reader) {
        return reader == codec ? sent : null;
    }

    private boolean sameBytes(UnreadList<?> other) {
        return other.codec == codec
                && other.sent.length() == sent.length()
                && sent.sameBytes(0, other.sent, 0, sent.length());
    }
}
