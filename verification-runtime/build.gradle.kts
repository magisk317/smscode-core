plugins {
    id("magisk.android.library")
}

android {
    namespace = "io.github.magisk317.smscode.verification.runtime"
}

dependencies {
    val verificationProjectPath = if (project.path.startsWith(":smscode-core:")) {
        ":smscode-core:verification"
    } else {
        ":verification"
    }
    implementation(project(verificationProjectPath))
    // xposed-kit deps are literal coordinates (artifact-first Wave 1): hosts own
    // the version catalog and carry the kit package registry (anonymous read).
    implementation("io.github.magisk317.kit:xposed-contract:1.0.1")
    implementation("io.github.magisk317.kit:xposed-logging:1.0.1")
    implementation("io.github.magisk317.kit:xposed-runtime:1.0.1")
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.core)
    testImplementation(libs.mockk)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

// Standalone publication (see the root build): a host include must not get
// kit publications injected into its own project graph.
if (rootProject.name == "magisk-smscode-core") {
    apply(plugin = "magisk.maven.publish")
}
