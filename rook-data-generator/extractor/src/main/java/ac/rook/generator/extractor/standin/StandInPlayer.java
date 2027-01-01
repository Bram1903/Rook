package ac.rook.generator.extractor.standin;

import com.mojang.authlib.GameProfile;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

import java.util.UUID;

public final class StandInPlayer extends Player {
    private static final GameProfile PROFILE = new GameProfile(new UUID(0L, 0L), "stand_in");

    public StandInPlayer(Level level) {
        //? if >=1.21.6 {
        super(level, PROFILE);
        //?} else {
        /*super(level, net.minecraft.core.BlockPos.ZERO, 0.0F, PROFILE);
        *///?}
    }

    //? if >=1.21.5 {
    @Override
    public GameType gameMode() {
        return GameType.SURVIVAL;
    }
    //?} else {
    /*@Override
    public boolean isSpectator() {
        return false;
    }

    @Override
    public boolean isCreative() {
        return false;
    }
    *///?}
}
