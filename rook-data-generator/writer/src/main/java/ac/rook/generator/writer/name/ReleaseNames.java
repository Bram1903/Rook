package ac.rook.generator.writer.name;

@FunctionalInterface
interface ReleaseNames {

    String newest(String table, String name);
}
