/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer;

import ac.rook.core.replay.playback.alert.RecordedAlert;

import java.util.List;

record ServerLog(List<String> calls) implements ViewerServer {

    @Override
    public void entered(long nanos) {
        calls.add("entered");
    }

    @Override
    public void alert(RecordedAlert alert) {}

    @Override
    public void openGui() {
        calls.add("open gui");
    }

    @Override
    public void sendWorld() {
        calls.add("send world");
    }

    @Override
    public void notEntered() {
        calls.add("not entered");
    }

    @Override
    public void ended() {
        calls.add("ended");
    }
}
