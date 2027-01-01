package rook.version

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

@CacheableTask
abstract class GenerateBuildInfo : DefaultTask() {

    @get:Input abstract val version: Property<GitVersion>

    @get:Input abstract val apiVersion: Property<String>

    @get:OutputDirectory abstract val sources: DirectoryProperty

    @TaskAction
    fun generate() {
        val file = sources.get().file("ac/rook/core/BuildInfo.java").asFile
        file.parentFile.mkdirs()
        file.writeText(source(version.get()))
    }

    // the commit's own time rather than the build's, so two builds of one commit stay the same bytes
    private fun source(version: GitVersion): String =
        """
        package ac.rook.core;

        public final class BuildInfo {

            public static final String VERSION = "$version";

            public static final String COMMIT = "${version.commit}";

            public static final long COMMIT_TIME = ${version.commitTime}L;

            public static final boolean MODIFIED = ${version.modified};

            public static final String API_VERSION = "${apiVersion.get()}";

            private BuildInfo() {}
        }

        """
            .trimIndent()
}
