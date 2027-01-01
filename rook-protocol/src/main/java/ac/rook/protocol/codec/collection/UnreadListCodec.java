/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.collection;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.CheckedEnds;
import ac.rook.protocol.codec.Codec;

import java.util.List;

// for a long list that few read and a player may fill, such as the pages of a book
public final class UnreadListCodec<T> implements Codec<List<T>> {
    private final ListCodec<T> list;

    public UnreadListCodec(ListCodec<T> list) {
        this.list = list;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        CheckedEnds checked = buffer.checkedEnds();
        int known = checked.end(index, this);
        if (known >= 0 && known <= end) {
            return known;
        }
        int place = checked.open(index);
        int at = list.skip(buffer, index, end);
        checked.close(place, at, this);
        return at;
    }

    @Override
    public List<T> decode(Buffer buffer, int index) {
        int end = skip(buffer, index, buffer.length());
        return new UnreadList<>(this, Buffer.copyOf(buffer, index, end), list.size(buffer, index));
    }

    @Override
    public int encode(Buffer buffer, int index, List<T> value) {
        Buffer sent = value instanceof UnreadList<T> unread ? unread.sentBy(this) : null;
        if (sent == null) {
            return list.encode(buffer, index, value);
        }
        buffer.putBytes(index, sent, 0, sent.length());
        return index + sent.length();
    }

    List<T> read(Buffer sent) {
        return list.decode(sent, 0);
    }
}
