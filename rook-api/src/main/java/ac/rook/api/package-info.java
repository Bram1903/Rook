/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
/**
 * The API of Rook. Start at {@link ac.rook.api.Rook#get()}.
 *
 * <p>Every method is safe from any thread unless it says otherwise. Types marked
 * {@link org.jetbrains.annotations.ApiStatus.NonExtendable} are only implemented by Rook, and can get new methods in
 * any release. Types and members marked {@link org.jetbrains.annotations.ApiStatus.Experimental} can change or
 * disappear in any release. Everything else stays compatible until the next major version.
 */
@NullMarked
package ac.rook.api;

import org.jspecify.annotations.NullMarked;
