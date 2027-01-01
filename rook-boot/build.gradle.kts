plugins {
    id("rook.java")
}

description = "What the loader and the anticheat share to boot: the contract between them, and the platforms Rook is published on."

dependencies {
    compileOnlyApi(libs.paper.api)

    testImplementation(libs.paper.api)
}
