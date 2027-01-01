/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.mitigation.setback;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

// 26.4 renamed Entity.doCheckFallDamage, and this compiles against an older server
final class FallLanding {

    private static final @Nullable MethodHandle RENAMED = findRenamed();

    private FallLanding() {}

    static void land(ServerPlayer player) {
        if (RENAMED == null) {
            player.doCheckFallDamage(0.0, 0.0, 0.0, true);
            return;
        }
        try {
            RENAMED.invokeExact(player, Vec3.ZERO, true);
        } catch (Throwable thrown) {
            throw new IllegalStateException("Could not land " + player.getScoreboardName(), thrown);
        }
    }

    private static @Nullable MethodHandle findRenamed() {
        try {
            return MethodHandles.publicLookup()
                    .findVirtual(
                            ServerPlayer.class,
                            "updateFallDistanceAndCheckFallDamageForClientControlledEntity",
                            MethodType.methodType(void.class, Vec3.class, boolean.class));
        } catch (NoSuchMethodException | IllegalAccessException before) {
            return null;
        }
    }
}
