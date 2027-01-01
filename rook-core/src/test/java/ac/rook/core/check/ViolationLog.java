/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.punishment.PunishmentCommand;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.registry.RegisteredCheck;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.check.violation.FlagGroup;
import ac.rook.core.check.violation.Violation;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.mod.ListedMod;
import ac.rook.core.player.RookPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// what each flag led to as one line, and a check that flags at every tick end and counts its calls
public final class ViolationLog implements ViolationListener {

    public static final CheckInfo EVERY_TICK =
            CheckInfo.of(CheckCategory.PACKET, "Every Tick", "Flags at every tick end");

    private final List<String> lines = new ArrayList<>();
    private int calls;
    private boolean cancels;

    public ViolationLog cancels() {
        cancels = true;
        return this;
    }

    public CheckRegistry registry(CheckInfo info) {
        return new CheckRegistry(List.of(new RegisteredCheck(info, EveryTick::new)));
    }

    public List<String> lines() {
        return lines;
    }

    public int calls() {
        return calls;
    }

    @Override
    public Optional<String> cancelledBy(RookPlayer player, Violation violation) {
        return cancels ? Optional.of("Staff") : Optional.empty();
    }

    @Override
    public void flag(RookPlayer player, Violation violation, boolean alerts) {
        lines.add("flag " + violation.check().name() + " " + violation.level() + " " + violation.details());
    }

    @Override
    public void alert(RookPlayer player, Violation violation, FlagGroup flags) {
        String types = flags.ofFamily() ? " " + flags.types() : "";
        lines.add("alert " + flags.level() + types);
    }

    @Override
    public boolean punish(RookPlayer player, Violation violation, PunishmentCommand command) {
        lines.add("punish " + violation.level() + " " + command.text());
        return true;
    }

    @Override
    public void disconnect(RookPlayer player, ListedMod mod) {
        lines.add("disconnect " + mod.name());
    }

    private final class EveryTick implements TickEndCheck {

        @Override
        public void tickEnd(RookPlayer player) {
            calls++;
            flag(player, "tick " + player.ticks().count());
        }
    }
}
