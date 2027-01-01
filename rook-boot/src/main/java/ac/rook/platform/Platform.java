/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.platform;

import ac.rook.platform.build.BuildVersion;
import ac.rook.platform.build.Channel;
import ac.rook.platform.build.PublishedBuild;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;

public interface Platform {

    String name();

    List<PublishedBuild> builds(Channel channel, String minecraft) throws IOException;

    Optional<PublishedBuild> build(BuildVersion version) throws IOException;

    InputStream download(PublishedBuild build) throws IOException;
}
