package rook

import org.gradle.api.provider.Property

interface RookCheckerOptions {

    val shape: Property<Boolean>

    val api: Property<Boolean>
}
