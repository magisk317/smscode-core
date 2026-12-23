plugins {
    id("magisk.android.library")
    id("magisk.android.room")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("org.jetbrains.kotlin.plugin.parcelize")
}

android {
    namespace = "io.github.magisk317.smscode.db.core"
}

dependencies {
    // xposed-kit deps are literal coordinates (artifact-first Wave 1): hosts own
    // the version catalog and carry the kit package registry (anonymous read).
    implementation("io.github.magisk317.kit:xposed-runtime:1.0.1")
    implementation("io.github.magisk317.kit:xposed-contract:1.0.1")
    val runtimeContractProjectPath = if (project.path.startsWith(":smscode-core:")) {
        ":smscode-core:contract"
    } else {
        ":contract"
    }
    val runtimeProjectPath = if (project.path.startsWith(":smscode-core:")) {
        ":smscode-core:runtime"
    } else {
        ":runtime"
    }
    api(project(runtimeContractProjectPath))
    implementation(project(runtimeProjectPath))
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)
}

// Standalone publication (see the root build): a host include must not get
// kit publications injected into its own project graph.
if (rootProject.name == "magisk-smscode-core") {
    apply(plugin = "magisk.maven.publish")
}
