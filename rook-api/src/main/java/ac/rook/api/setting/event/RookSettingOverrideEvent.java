/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.setting.event;

import org.jetbrains.annotations.ApiStatus;

/**
 * Raised after an override of {@link ac.rook.api.setting.RookSettings#override} started or ended.
 *
 * <p>Not raised if the value stays the same.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookSettingOverrideEvent extends RookSettingChangeEvent {}
