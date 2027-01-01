/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.event;

import org.jetbrains.annotations.ApiStatus;

/**
 * An event of Rook.
 *
 * <p>An event no longer changes after every listener was called, so it can be stored and read on any thread.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookEvent {}
