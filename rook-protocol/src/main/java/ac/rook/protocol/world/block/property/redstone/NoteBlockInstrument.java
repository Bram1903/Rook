/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.block.property.redstone;

public final class NoteBlockInstrument {
    public static final NoteBlockInstrument HARP = new NoteBlockInstrument("harp");
    public static final NoteBlockInstrument BASEDRUM = new NoteBlockInstrument("basedrum");
    public static final NoteBlockInstrument SNARE = new NoteBlockInstrument("snare");
    public static final NoteBlockInstrument HAT = new NoteBlockInstrument("hat");
    public static final NoteBlockInstrument BASS = new NoteBlockInstrument("bass");
    public static final NoteBlockInstrument FLUTE = new NoteBlockInstrument("flute");
    public static final NoteBlockInstrument BELL = new NoteBlockInstrument("bell");
    public static final NoteBlockInstrument GUITAR = new NoteBlockInstrument("guitar");
    public static final NoteBlockInstrument CHIME = new NoteBlockInstrument("chime");
    public static final NoteBlockInstrument XYLOPHONE = new NoteBlockInstrument("xylophone");
    public static final NoteBlockInstrument IRON_XYLOPHONE = new NoteBlockInstrument("iron_xylophone");
    public static final NoteBlockInstrument COW_BELL = new NoteBlockInstrument("cow_bell");
    public static final NoteBlockInstrument DIDGERIDOO = new NoteBlockInstrument("didgeridoo");
    public static final NoteBlockInstrument BIT = new NoteBlockInstrument("bit");
    public static final NoteBlockInstrument BANJO = new NoteBlockInstrument("banjo");
    public static final NoteBlockInstrument PLING = new NoteBlockInstrument("pling");
    public static final NoteBlockInstrument TRUMPET = new NoteBlockInstrument("trumpet");
    public static final NoteBlockInstrument TRUMPET_EXPOSED = new NoteBlockInstrument("trumpet_exposed");
    public static final NoteBlockInstrument TRUMPET_OXIDIZED = new NoteBlockInstrument("trumpet_oxidized");
    public static final NoteBlockInstrument TRUMPET_WEATHERED = new NoteBlockInstrument("trumpet_weathered");
    public static final NoteBlockInstrument ZOMBIE = new NoteBlockInstrument("zombie");
    public static final NoteBlockInstrument SKELETON = new NoteBlockInstrument("skeleton");
    public static final NoteBlockInstrument CREEPER = new NoteBlockInstrument("creeper");
    public static final NoteBlockInstrument DRAGON = new NoteBlockInstrument("dragon");
    public static final NoteBlockInstrument WITHER_SKELETON = new NoteBlockInstrument("wither_skeleton");
    public static final NoteBlockInstrument PIGLIN = new NoteBlockInstrument("piglin");
    public static final NoteBlockInstrument CUSTOM_HEAD = new NoteBlockInstrument("custom_head");

    private final String name;

    private NoteBlockInstrument(String name) {
        this.name = name;
    }

    public String name() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }
}
