/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer;

import ac.rook.core.replay.playback.alert.RecordedAlert;

final class SilentServer implements ViewerServer {

    @Override
    public void entered(long nanos) {}

    @Override
    public void alert(RecordedAlert alert) {}

    @Override
    public void openGui() {}

    @Override
    public void sendWorld() {}

    @Override
    public void notEntered() {}

    @Override
    public void ended() {}
}
