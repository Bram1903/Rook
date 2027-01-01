/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.setting.event;

import org.jetbrains.annotations.ApiStatus;

/**
 * Raised after the configuration files were reloaded, even if no {@link ac.rook.api.setting.RookSetting} changed.
 *
 * <p>Not raised on a connection thread or a server thread. Not raised if the reload failed.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookReloadEvent extends RookSettingChangeEvent {}
