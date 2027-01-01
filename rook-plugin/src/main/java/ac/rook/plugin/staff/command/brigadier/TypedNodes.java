/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.brigadier;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class TypedNodes {

    private TypedNodes() {}

    static List<String> words(CommandContext<CommandSourceStack> context) {
        List<String> words = new ArrayList<>();
        for (ParsedCommandNode<CommandSourceStack> parsed : context.getNodes()) {
            if (parsed.getNode() instanceof ArgumentCommandNode<?, ?> node) {
                words.add(context.getArgument(node.getName(), String.class));
            }
        }
        return words;
    }

    static Set<String> literals(CommandContext<CommandSourceStack> context) {
        Set<String> literals = new HashSet<>();
        for (ParsedCommandNode<CommandSourceStack> parsed : context.getNodes()) {
            if (parsed.getNode() instanceof LiteralCommandNode<?>) {
                literals.add(parsed.getNode().getName());
            }
        }
        return literals;
    }
}
