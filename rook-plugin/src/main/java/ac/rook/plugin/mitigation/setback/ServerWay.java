/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.mitigation.setback;

import ac.rook.protocol.geometry.vector.Vector3d;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Bukkit;

// where the server may move a player or a vehicle by itself
final class ServerWay {

    private static final double INSIDE = 1.0E-7; // Entity.canFallAtLeast

    private ServerWay() {}

    // no block and no entity came there since the way was simulated. One that is stuck already goes on
    static boolean open(ServerPlayer player, Vec3 to) {
        Vec3 move = to.subtract(player.position());
        AABB box = player.getBoundingBox().deflate(INSIDE);
        AABB fall = box.expandTowards(0.0, move.y, 0.0);
        AABB end = box.move(move);
        return reachable(player.level(), to, end) && (!fits(player, box) || fits(player, fall) && fits(player, end));
    }

    private static boolean fits(Entity entity, AABB box) {
        return entity.level().noCollision(entity, box);
    }

    // loads no chunk, and is no other region's on Folia
    static boolean reachable(Level level, Vec3 to, AABB box) {
        return level instanceof ServerLevel server
                && server.areChunksLoadedForMove(box)
                && Bukkit.isOwnedByCurrentRegion(server.getWorld(), Mth.floor(to.x) >> 4, Mth.floor(to.z) >> 4, 1);
    }

    static boolean ownRegion(ServerPlayer player, Vector3d to) {
        return Bukkit.isOwnedByCurrentRegion(player.level().getWorld(), Mth.floor(to.x()) >> 4, Mth.floor(to.z()) >> 4);
    }
}
