/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.hud.scoreboard;

import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.scores.DisplaySlot;

import java.util.List;

public final class SetDisplayObjective extends ClientboundPacket {
    private static final ObjectField<DisplaySlot> SLOT = new ObjectField<>(0);
    private static final ObjectField<String> OBJECTIVE_NAME = new ObjectField<>(1);
    private static final List<DisplaySlot> SLOTS = List.of(
            DisplaySlot.LIST,
            DisplaySlot.SIDEBAR,
            DisplaySlot.BELOW_NAME,
            DisplaySlot.TEAM_BLACK,
            DisplaySlot.TEAM_DARK_BLUE,
            DisplaySlot.TEAM_DARK_GREEN,
            DisplaySlot.TEAM_DARK_AQUA,
            DisplaySlot.TEAM_DARK_RED,
            DisplaySlot.TEAM_DARK_PURPLE,
            DisplaySlot.TEAM_GOLD,
            DisplaySlot.TEAM_GRAY,
            DisplaySlot.TEAM_DARK_GRAY,
            DisplaySlot.TEAM_BLUE,
            DisplaySlot.TEAM_GREEN,
            DisplaySlot.TEAM_AQUA,
            DisplaySlot.TEAM_RED,
            DisplaySlot.TEAM_LIGHT_PURPLE,
            DisplaySlot.TEAM_YELLOW,
            DisplaySlot.TEAM_WHITE);

    public SetDisplayObjective(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec objectiveName = OBJECTIVE_NAME.as(new StringCodec());
        codecs.from(
                Release.V1_21_4,
                SLOT.as(new ConstantCodec<>(new VarIntCodec(), OutOfBounds.ZERO, SLOTS)),
                objectiveName);
    }

    public DisplaySlot slot() {
        return values.objectAt(SLOT);
    }

    public void slot(DisplaySlot slot) {
        values.set(SLOT, slot);
    }

    public String objectiveName() {
        return values.objectAt(OBJECTIVE_NAME);
    }

    public void objectiveName(String objectiveName) {
        values.set(OBJECTIVE_NAME, objectiveName);
    }
}
