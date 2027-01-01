/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.hit;

import ac.rook.core.ray.Ray;
import ac.rook.protocol.registry.Identifier;

import java.util.Locale;

public final class BlockHitText {

    private BlockHitText() {}

    public static String reach(BlockHit hit) {
        String format = hit.outOfReach()
                ? "%d %d %d at least %.3f blocks away, reach %.3f"
                : "%d %d %d %.3f blocks away, reach %.3f";
        double distance = hit.outOfReach() ? hit.minDistance() : hit.nearest();
        return String.format(Locale.ROOT, format, hit.x(), hit.y(), hit.z(), distance, hit.range());
    }

    public static String raycast(BlockHit hit) {
        String face = hit.face().name().toLowerCase(Locale.ROOT);
        return position(hit) + " on its " + face + " side, " + look(hit);
    }

    public static String position(BlockHit hit) {
        return hit.x() + " " + hit.y() + " " + hit.z();
    }

    private static String look(BlockHit hit) {
        if (hit.cutOff()) {
            return "not looking at the border there";
        }
        if (hit.withoutOutline()) {
            return "the block cannot be targeted";
        }
        if (hit.faceHidden()) {
            return "the side cannot be seen from there";
        }
        if (hit.nearest() != Ray.NO_HIT) {
            return "looking at another side";
        }
        Identifier stoppedBy = hit.stoppedBy();
        return stoppedBy == null ? "not looking at the block" : "blocked by " + stoppedBy.path();
    }
}
