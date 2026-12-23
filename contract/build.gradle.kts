plugins {
    id("magisk.kotlin.library")
    id("org.jetbrains.kotlin.plugin.serialization")
}

dependencies {
    // xposed-kit deps are literal coordinates (artifact-first Wave 1): hosts own
    // the version catalog and carry the kit package registry (anonymous read).
    api("io.github.magisk317.kit:xposed-contract:1.0.1")
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

// Standalone publication (see the root build): a host include must not get
// kit publications injected into its own project graph.
if (rootProject.name == "magisk-smscode-core") {
    apply(plugin = "magisk.maven.publish")
}
