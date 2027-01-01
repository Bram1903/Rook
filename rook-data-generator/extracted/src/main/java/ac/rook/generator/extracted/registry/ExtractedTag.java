package ac.rook.generator.extracted.registry;

import java.util.List;

public record ExtractedTag(String registry, String name, List<String> members) {}
