package ac.rook.generator.extractor;

import ac.rook.generator.extracted.ExtractedRelease;
import ac.rook.generator.extracted.file.ReleaseWriter;
import ac.rook.generator.extractor.block.Blocks;
import ac.rook.generator.extractor.entity.Entities;
import ac.rook.generator.extractor.game.Game;
import ac.rook.generator.extractor.item.Items;
import ac.rook.generator.extractor.menu.Menus;
import ac.rook.generator.extractor.registry.Registries;
import ac.rook.generator.extractor.standin.StandInLevel;
import net.minecraft.world.level.Level;

import java.io.PrintStream;
import java.nio.file.Path;

public final class Extractor {

    private Extractor() {}

    public static void main(String[] arguments) {
        PrintStream errors = System.err; // Bootstrap puts a logger in its place
        try {
            new ReleaseWriter().write(extract(arguments[0]), Path.of(arguments[1]));
        } catch (RuntimeException exception) {
            exception.printStackTrace(errors);
            System.exit(1);
        }
        System.exit(0); // vanilla's own threads would go on
    }

    private static ExtractedRelease extract(String release) {
        Game game = Game.start();
        if (!game.release().equals(release)) {
            throw new IllegalStateException("Expected " + release + " but this is " + game.release());
        }
        Level level = new StandInLevel(game.registries()).make();
        return new ExtractedRelease(
                release,
                game.protocol(),
                new Registries(game.registries()).extract(),
                new Blocks(game.registries()).extract(),
                new Items(game.registries()).extract(),
                new Entities(level).extract(),
                new Menus(level).extract());
    }
}
