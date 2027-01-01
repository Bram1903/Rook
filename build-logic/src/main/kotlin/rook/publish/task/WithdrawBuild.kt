package rook.publish.task

import org.gradle.api.provider.Property
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

@DisableCachingByDefault(because = "Changes the platforms")
abstract class WithdrawBuild : PublishTask() {

    @get:Internal abstract val build: Property<String>

    @TaskAction
    fun withdraw() {
        publisher().withdraw(build.get())
    }
}
