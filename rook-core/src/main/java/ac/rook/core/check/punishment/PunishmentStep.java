/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.punishment;

import ac.rook.core.check.config.Threshold;
import ac.rook.core.config.section.ConfigSection;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public record PunishmentStep(Threshold threshold, String run) {

    private static final String PUNISH = "punish";
    private static final PunishmentStep NONE = new PunishmentStep(Threshold.NEVER, "");

    // 0 is never
    public static List<PunishmentStep> banAt(int level) {
        return level == 0 ? List.of() : List.of(new PunishmentStep(new Threshold(level, 0), PunishmentCommand.BAN));
    }

    public static List<PunishmentStep> readAll(
            ConfigSection check, List<PunishmentStep> defaults, Predicate<String> command) {
        List<ConfigSection> sections = check.sections(PUNISH, Math.max(1, defaults.size()));
        if (sections.isEmpty()) {
            return defaults;
        }
        boolean listed = check.has(PUNISH + ".1");
        List<PunishmentStep> steps = new ArrayList<>(sections.size());
        for (int index = 0; index < sections.size(); index++) {
            PunishmentStep fallback = !listed && index < defaults.size() ? defaults.get(index) : NONE;
            PunishmentStep step = read(sections.get(index), fallback, command);
            if (!step.equals(NONE)) {
                steps.add(step);
            }
        }
        return List.copyOf(steps);
    }

    public boolean last(List<PunishmentStep> steps) {
        return steps.stream()
                .noneMatch(step -> !step.run().isEmpty() && step.threshold().at() > threshold.at());
    }

    private static PunishmentStep read(ConfigSection step, PunishmentStep fallback, Predicate<String> command) {
        Threshold threshold = Threshold.read(step, fallback.threshold());
        if (step.has("run")) {
            return new PunishmentStep(threshold, written(step, command));
        }
        boolean unnamed = threshold.at() > 0
                && fallback.threshold().at() == 0
                && fallback.run().isEmpty();
        return new PunishmentStep(threshold, step.text("run", unnamed ? PunishmentCommand.BAN : fallback.run()));
    }

    // a command that does not exist punishes nobody, and never becomes the ban of the defaults
    private static String written(ConfigSection step, Predicate<String> command) {
        String run = step.text("run", "");
        if (run.isEmpty() || command.test(run)) {
            return run;
        }
        step.report("run", "unknown command " + run);
        return "";
    }
}
