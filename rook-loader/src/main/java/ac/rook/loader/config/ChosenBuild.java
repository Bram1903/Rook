/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.loader.config;

import ac.rook.platform.build.BuildVersion;
import ac.rook.platform.build.Channel;

// which Rook the owner wants
public sealed interface ChosenBuild {

    record Newest(Channel channel) implements ChosenBuild {}

    record Pinned(BuildVersion version) implements ChosenBuild {}

    record Local() implements ChosenBuild {}
}
