/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.view.slot;

import ac.rook.core.config.message.gui.ControlsText;
import ac.rook.plugin.staff.gui.view.Click;
import org.bukkit.permissions.Permissible;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

public record Slot(Icon icon, Optional<Action> click, Optional<Action> rightClick) {

    public static Slot of(Icon icon) {
        return new Slot(icon, Optional.empty(), Optional.empty());
    }

    public Slot onClick(Consumer<Click> run) {
        return new Slot(icon, Optional.of(new Action(Optional.empty(), false, run)), rightClick);
    }

    public Slot onClick(String permission, Consumer<Click> run) {
        return new Slot(icon, Optional.of(new Action(Optional.of(permission), false, run)), rightClick);
    }

    // a click does the first action where there is no second one
    public Slot onRightClick(String permission, Consumer<Click> run) {
        return new Slot(icon, click, Optional.of(new Action(Optional.of(permission), false, run)));
    }

    public Slot onRightClick(Consumer<Click> run) {
        return new Slot(icon, click, Optional.of(new Action(Optional.empty(), false, run)));
    }

    public Slot onShiftClick(String permission, Consumer<Click> run) {
        return new Slot(icon, Optional.of(new Action(Optional.of(permission), true, run)), Optional.empty());
    }

    public Optional<Action> action(boolean right) {
        return right && rightClick.isPresent() ? rightClick : click;
    }

    Slot withHint(ControlsText text) {
        boolean confirms = click.isPresent() && click.get().shift();
        return confirms ? new Slot(icon.gap().line(text.confirm()), click, rightClick) : this;
    }

    boolean locked(Permissible viewer) {
        return click.isPresent()
                && Stream.of(click, rightClick).flatMap(Optional::stream).noneMatch(action -> action.allows(viewer));
    }

    public record Action(Optional<String> permission, boolean shift, Consumer<Click> run) {

        public boolean allows(Permissible viewer) {
            return permission.isEmpty() || viewer.hasPermission(permission.get());
        }
    }
}
