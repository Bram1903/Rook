package ac.rook.generator.extractor.game;

import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.Bootstrap;

public record Game(String release, int protocol, RegistryAccess registries) {

    public static Game start() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        RegistryAccess registries = new DataPack().load();
        //? if >=1.21.6 {
        return new Game(
                SharedConstants.getCurrentVersion().name(),
                SharedConstants.getCurrentVersion().protocolVersion(),
                registries);
        //?} else {
        /*return new Game(
                SharedConstants.getCurrentVersion().getName(),
                SharedConstants.getCurrentVersion().getProtocolVersion(),
                registries);
        *///?}
    }
}
