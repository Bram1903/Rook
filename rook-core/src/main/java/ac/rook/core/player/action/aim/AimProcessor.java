/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim;

import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.aim.action.TickActions;
import ac.rook.core.player.action.aim.mouse.AimRotation;
import ac.rook.core.player.action.aim.mouse.MeasuredSensitivity;
import ac.rook.core.player.action.aim.mouse.MouseSensitivity;
import ac.rook.core.player.action.aim.mouse.RotationDelta;
import ac.rook.core.player.action.aim.target.AimTargets;
import ac.rook.core.player.action.aim.target.TargetOffset;
import ac.rook.core.player.action.aim.target.TargetPosition;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.player.replica.inventory.use.UsingItem;
import ac.rook.core.ray.PossibleEyes;
import ac.rook.core.simulation.environment.TickBuilder;
import ac.rook.protocol.world.item.ItemType;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.OptionalDouble;

@Getter
public final class AimProcessor {

    private static final int MAX_TICKS = 100; // five seconds

    @Getter(AccessLevel.NONE)
    private final RookPlayer player;

    @Getter(AccessLevel.NONE)
    private final ViolationListener listener;

    private final AimHistory<AimRotation> rotations = new AimHistory<>(MAX_TICKS, AimRotation::new);
    private final AimHistory<TickActions> actions = new AimHistory<>(MAX_TICKS, TickActions::new);
    private final AimTargets targets;
    private final MouseSensitivity sensitivity = new MouseSensitivity();
    private final MeasuredSensitivity measuredSensitivity = new MeasuredSensitivity();

    @Getter(AccessLevel.NONE)
    private final PossiblePosition eyes = new PossiblePosition();

    @Getter(AccessLevel.NONE)
    private boolean mayBeScoping;

    public AimProcessor(RookPlayer player, ViolationListener listener) {
        this.player = player;
        this.listener = listener;
        this.targets = new AimTargets(player);
    }

    public boolean tickEnd() {
        boolean mayHaveBeenScoping = mayBeScoping;
        mayBeScoping = mayUseSpyglass(player.inventory().usingItem());
        boolean byMouse = onlyByMouse();
        rotations
                .next()
                .set(
                        player.positions().previous(),
                        player.positions().current(),
                        byMouse,
                        !player.rotations().vehicleMayHaveRotated(),
                        mayBeScoping || mayHaveBeenScoping,
                        sensitivity);
        measureSensitivity();
        targets.addNew();
        updateEyes();
        targets.tickEnd(eyes);
        actions.next().set(player, eyes);
        return byMouse;
    }

    private void updateEyes() {
        eyes.clear();
        if (targets.count() == 0 && player.blockHits().count() == 0) {
            return;
        }
        PossibleEyes possible = player.trackers().pick().eyes(player.ticks().count());
        for (int index = 0; index < possible.count(); index++) {
            eyes.include(possible.at(index));
        }
    }

    public boolean offset(int rotationTicksAgo, TargetPosition target, TargetOffset into) {
        AimRotation rotation = rotations.get(rotationTicksAgo);
        return into.set(rotation.yaw(), rotation.pitch(), target);
    }

    public void delta(int fromTicksAgo, int toTicksAgo, RotationDelta into) {
        into.set(rotations, fromTicksAgo, toTicksAgo, sensitivity);
    }

    private void measureSensitivity() {
        OptionalDouble before = measuredSensitivity.value();
        if (measuredSensitivity.update(sensitivity)) {
            listener.sensitivity(player, before, sensitivity.sensitivity());
        }
    }

    private boolean onlyByMouse() {
        TickBuilder simulation = player.trackers().simulation();
        return player.rotations().onlyByMouse() && !simulation.movedUnseen() && !simulation.mayBeAsleep();
    }

    private static boolean mayUseSpyglass(UsingItem usingItem) {
        for (int index = 0; index < usingItem.possibleCount(); index++) {
            SlotContents stacks = usingItem.handInUse(index);
            if (stacks != null && stacks.any(stack -> ItemType.SPYGLASS.equals(stack.type()))) {
                return true;
            }
        }
        return false;
    }
}
