package ac.rook.generator.extractor.entity.dimensions;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;

final class Babies {

    private Babies() {}

    // false for a type that has none, and vanilla takes a small armor stand for one
    static boolean make(Entity entity) {
        if (entity instanceof ArmorStand stand) {
            stand.getEntityData().set(ArmorStand.DATA_CLIENT_FLAGS, (byte) ArmorStand.CLIENT_FLAG_SMALL);
        } else if (entity instanceof Mob mob) {
            mob.setBaby(true);
        }
        return entity instanceof LivingEntity living && living.isBaby();
    }
}
