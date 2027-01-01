package rook.jar.reference

import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.Input

interface ServerLibraries {

    @get:Input val release: Property<String>

    @get:Classpath val jars: ConfigurableFileCollection
}
