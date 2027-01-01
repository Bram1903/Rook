package rook.publish.platform

import rook.publish.NewBuild
import rook.publish.PublishedBuild

interface PublishPlatform {

    val name: String

    fun builds(): List<PublishedBuild>

    fun publish(build: NewBuild)

    fun release(build: PublishedBuild, changelog: String)

    fun withdraw(build: PublishedBuild)
}
