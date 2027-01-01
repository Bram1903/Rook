/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.sound;

public final class SoundSource {
    public static final SoundSource MASTER = new SoundSource("master");
    public static final SoundSource MUSIC = new SoundSource("music");
    public static final SoundSource RECORDS = new SoundSource("records");
    public static final SoundSource WEATHER = new SoundSource("weather");
    public static final SoundSource BLOCKS = new SoundSource("blocks");
    public static final SoundSource HOSTILE = new SoundSource("hostile");
    public static final SoundSource NEUTRAL = new SoundSource("neutral");
    public static final SoundSource PLAYERS = new SoundSource("players");
    public static final SoundSource AMBIENT = new SoundSource("ambient");
    public static final SoundSource VOICE = new SoundSource("voice");
    public static final SoundSource UI = new SoundSource("ui");

    private final String name;

    private SoundSource(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return name;
    }
}
