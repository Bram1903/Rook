package ac.rook.generator.extracted.registry;

import ac.rook.generator.extracted.Bytes;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.SortedMap;

public record ExtractedRegistries(
        SortedMap<String, List<@Nullable String>> tables,
        List<ExtractedTag> tags,
        SortedMap<String, List<Bytes>> definitions) {}
