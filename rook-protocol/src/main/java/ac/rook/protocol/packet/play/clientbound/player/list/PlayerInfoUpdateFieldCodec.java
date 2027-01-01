/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.player.list;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.constant.ConstantSetCodec;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.field.values.StoredValues;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.unsigned.UnsignedByteCodec;
import ac.rook.protocol.codec.sent.NumberedCodec;
import ac.rook.protocol.network.profile.GameProfileCodec;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate.Action;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate.Entry;
import ac.rook.protocol.world.entity.player.list.EntryListCodec;
import ac.rook.protocol.world.entity.player.list.EntryPart;
import ac.rook.protocol.world.entity.player.mode.GameModeCodec;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class PlayerInfoUpdateFieldCodec implements FieldCodec {
    private static final NumberCodec ACTIONS = new UnsignedByteCodec();
    private static final GameModeCodec GAME_MODE = new GameModeCodec();

    private final ObjectField<Set<Action>> actions;
    private final ObjectField<List<Entry>> entries;
    private final List<Action> byBit;
    private final List<EntryPart<Entry, ?>> parts;
    private final GameProfileCodec profile;
    private final ConstantSetCodec<Action> numbered;
    private final @Nullable EntryListCodec<Entry>[] entriesByBits;

    @SuppressWarnings("unchecked")
    public PlayerInfoUpdateFieldCodec(
            ObjectField<Set<Action>> actions,
            ObjectField<List<Entry>> entries,
            List<Action> byBit,
            List<EntryPart<Entry, ?>> parts,
            GameProfileCodec profile) {
        this.actions = actions;
        this.entries = entries;
        this.byBit = List.copyOf(byBit);
        this.parts = List.copyOf(parts);
        this.profile = profile;
        this.numbered = new ConstantSetCodec<>(ACTIONS, byBit);
        this.entriesByBits = (@Nullable EntryListCodec<Entry>[]) new EntryListCodec<?>[1 << parts.size()];
    }

    @Override
    public long fields() {
        return actions.bit() | entries.bit();
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = ACTIONS.skip(buffer, index, end);
        return at < 0 ? -1 : entries(ACTIONS.decode(buffer, index)).skip(buffer, at, end);
    }

    @Override
    public void decode(Buffer buffer, int index, int end, StoredValues values) {
        decodeField(actions.index(), buffer, index, end, values);
        decodeField(entries.index(), buffer, index, end, values);
    }

    @Override
    public void decodeField(int field, Buffer buffer, int index, int end, StoredValues values) {
        long bits = ACTIONS.decode(buffer, index);
        Object decoded = field == actions.index()
                ? numbered.valueOf(bits)
                : entries(bits).decode(buffer, ACTIONS.skip(buffer, index, end));
        values.storeObject(field, decoded);
    }

    @Override
    public int encode(Buffer buffer, int index, FieldValues values) {
        if (values.hasSentNumber(actions.index())) {
            long sent = values.number(actions.index());
            int at = numbered.encodeNumber(buffer, index, sent);
            return entries(sent).encode(buffer, at, values.objectAt(entries));
        }
        long bits = 0;
        for (Action action : values.objectAt(actions)) {
            int bit = byBit.indexOf(action);
            if (bit < 0) {
                throw new IllegalArgumentException("Unknown action " + action + " in this release");
            }
            bits |= 1L << bit;
        }
        int at = ACTIONS.encode(buffer, index, bits);
        return entries(bits).encode(buffer, at, values.objectAt(entries));
    }

    @Override
    public @Nullable NumberedCodec<?> numbered(int field) {
        return field == actions.index() ? numbered : null;
    }

    void forEachPlayer(Buffer buffer, int index, PlayerSink sink) {
        long bits = ACTIONS.decode(buffer, index);
        int name = part(bits, Action.ADD_PLAYER);
        int gameMode = part(bits, Action.UPDATE_GAME_MODE);
        entries(bits)
                .walk(
                        buffer,
                        ACTIONS.skip(buffer, index, buffer.length()),
                        (id, starts) -> sink.player(
                                id,
                                name < 0 ? null : profile.name(buffer, starts[name]),
                                gameMode < 0 ? null : GAME_MODE.decode(buffer, starts[gameMode])));
    }

    // which part of an entry has it, -1 for none
    private int part(long bits, Action action) {
        long bit = 1L << byBit.indexOf(action);
        return (bits & bit) == 0 ? -1 : Long.bitCount(bits & (bit - 1));
    }

    // a bit the release does not know is passed over, as vanilla's client does
    private EntryListCodec<Entry> entries(long bits) {
        int known = (int) bits & entriesByBits.length - 1;
        EntryListCodec<Entry> codec = entriesByBits[known];
        if (codec == null) {
            codec = entriesOf(known);
            // a codec never changes, so two threads that make the same one at once only make it twice
            entriesByBits[known] = codec;
        }
        return codec;
    }

    private EntryListCodec<Entry> entriesOf(int known) {
        List<EntryPart<Entry, ?>> sent = new ArrayList<>();
        for (int bit = 0; bit < parts.size(); bit++) {
            if ((known & (1 << bit)) != 0) {
                sent.add(parts.get(bit));
            }
        }
        return new EntryListCodec<>(Entry::of, Entry::profileId, List.copyOf(sent));
    }
}
