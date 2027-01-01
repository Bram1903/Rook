package rook.checker.shape

import javax.lang.model.element.Modifier

enum class FieldOrder {
    CONSTANT,
    FINAL,
    CHANGING;

    companion object {

        fun of(modifiers: Set<Modifier>): FieldOrder =
            when {
                Modifier.STATIC in modifiers -> CONSTANT
                Modifier.FINAL in modifiers -> FINAL
                else -> CHANGING
            }
    }
}
