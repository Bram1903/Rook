/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.field.codec.action;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.RequiredCodec;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class ActionPart<A, T> {
    private final NullableField<T> field;
    private final NullableCodec<T> codec;
    private final List<A> actions;
    private final boolean required;

    private ActionPart(NullableField<T> field, NullableCodec<T> codec, List<A> actions, boolean required) {
        this.field = field;
        this.codec = codec;
        this.actions = List.copyOf(actions);
        this.required = required;
    }

    public ActionPart(NullableField<T> field, Codec<T> codec, List<A> actions) {
        this(field, new RequiredCodec<>(codec), actions, true);
    }

    public static <A, T> ActionPart<A, T> optional(NullableField<T> field, NullableCodec<T> codec, List<A> actions) {
        return new ActionPart<>(field, codec, actions, false);
    }

    NullableField<T> field() {
        return field;
    }

    NullableCodec<T> codec() {
        return codec;
    }

    boolean required() {
        return required;
    }

    boolean appliesTo(@Nullable A action) {
        return action != null && actions.contains(action);
    }
}
