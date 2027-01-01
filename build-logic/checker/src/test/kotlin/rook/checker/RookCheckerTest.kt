package rook.checker

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class RookCheckerTest {

    @Test
    fun namesAndCommentsHaveNoBannedWord() {
        val source =
            """
            // a verdict in a comment
            class ClaimedMove {
                /* trust */ int fastestTick; // the answer
                void askServer(int told) { String url = "http://answer"; }
                @Override public String toString() { return "judge"; }
                int askew;
            }
            """
                .trimIndent()

        assertThat(TestCompiler.errors(source))
            .containsExactlyInAnyOrder(
                "2: ClaimedMove: \"claimed\" is a banned word, say sent",
                "3: fastestTick: \"fastest\" is a banned word, say max",
                "4: askServer: \"ask\" is a banned word, say find, query or request",
                "4: told: \"told\" is a banned word, say sent or alerted",
                "2: comment on line 1: \"verdict\" is a banned word, say flag or violation",
                "2: comment on line 3: \"trust\" is a banned word, say check",
            )
    }

    @Test
    fun fieldsStandInOrderAboveTheMethods() {
        val source =
            """
            class Order {
                private int changing;
                private final int kept = 1;
                private static final int CONSTANT = 1;
                void method() {}
                private int below;
                enum Color { RED, BLUE; static final int A = 1; int b; }
                record Pair(int left, int right) { static final int C = 1; }
            }
            """
                .trimIndent()

        assertThat(TestCompiler.errors(source, shape = true))
            .containsExactly(
                "3: kept: order fields as constants, final, other",
                "4: CONSTANT: order fields as constants, final, other",
                "6: below: fields go above methods",
            )
        assertThat(TestCompiler.errors(source)).isEmpty()
    }

    @Test
    fun aMethodStaysSmall() {
        val branches = "if (a == 1) a++; ".repeat(11)
        val source =
            """
            class Size {
                Size(int a, int b, int c, int d, int e, int f, int g, int h) {}
                void parameters(int a, int b, int c, int d, int e, int f, int g, int h) {}
                void depth(boolean a) { if (a) { for (;;) { while (a) { do { a = !a; } while (a); } } } }
                void branches(int a) { $branches }
                void chain(int a) { if (a == 1) a++; else if (a == 2) a++; else if (a == 3) a++; else if (a == 4) a++; }
                void lambda(boolean a) { if (a) { if (a) { if (a) { Runnable run = () -> { if (a) run(); }; } } } }
                void run() {}
            }
            """
                .trimIndent()

        assertThat(TestCompiler.errors(source, shape = true))
            .containsExactly(
                "3: parameters: at most 7 parameters",
                "4: depth: at most 3 levels of if and loops",
                "5: branches: at most 10 ifs and loops in a method",
            )
    }

    @Test
    fun valuesOfTheProtocolAreComparedWithEquals() {
        val source =
            """
            package ac.rook.sample;
            import ac.rook.protocol.type.*;
            import java.util.*;
            class Equality {
                boolean equal(Position a, Position b) { return a == b; }
                boolean different(Position a, Position b) { return a != b; }
                boolean below(Special a, Shape b) { return b == a; }
                boolean shape(Shape a, Shape b) { return a == b; }
                boolean empty(Position a) { return a == null; }
                @SuppressWarnings("ReferenceEquality") boolean marked(Position a, Position b) { return a == b; }
                Map<Position, String> keys = new IdentityHashMap<>();
                Map<String, Position> values = new IdentityHashMap<>();
            }
            """
                .trimIndent()

        assertThat(TestCompiler.errors(source, *PROTOCOL))
            .containsExactly(
                "5: Position is compared by value, use equals instead of ==",
                "6: Position is compared by value, use equals instead of !=",
                "7: Special is compared by value, use equals instead of ==",
                "11: Position is compared by value, use HashMap instead of IdentityHashMap",
            )
    }

    @Test
    fun aStablePartOfTheApiUsesNoExperimentalType() {
        val experimental =
            "package org.jetbrains.annotations; public class ApiStatus { public @interface Experimental {} }"
        val limit =
            "package api; @org.jetbrains.annotations.ApiStatus.Experimental public interface Limit { Limit next(); }"
        val stable =
            """
            package api;
            import org.jetbrains.annotations.ApiStatus;
            import java.util.Optional;
            public interface Scope extends Limit {
                Optional<Limit> limit();
                boolean covers(Limit limit);
                @ApiStatus.Experimental Limit marked();
                Scope every();
                private void hidden(Limit limit) {}
                static void body() { Limit limit = null; }
            }
            """
                .trimIndent()
        val internal = "package api.internal; public class Builder { public api.Limit limit; }"

        assertThat(TestCompiler.errors(experimental, limit, stable, internal, api = true))
            .containsExactlyInAnyOrder(
                "4: Scope: Limit is experimental, so what uses it is too",
                "5: limit: Limit is experimental, so what uses it is too",
                "6: covers: Limit is experimental, so what uses it is too",
            )
        assertThat(TestCompiler.errors(experimental, limit, stable)).isEmpty()
    }

    private companion object {
        val PROTOCOL =
            arrayOf(
                "package ac.rook.protocol.type; public record Position(int x) {}",
                "package ac.rook.protocol.type; public interface Shape {}",
                "package ac.rook.protocol.type; public class Key { public boolean equals(Object other) { return true; } }",
                "package ac.rook.protocol.type; public class Special extends Key implements Shape {}",
            )
    }
}
