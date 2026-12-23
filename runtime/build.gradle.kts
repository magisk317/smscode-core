plugins {
    id("magisk.android.library")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "io.github.magisk317.smscode.runtime.common"
}

dependencies {
    // xposed-kit deps are literal coordinates (artifact-first Wave 1): hosts own
    // the version catalog and carry the kit package registry (anonymous read).
    implementation("io.github.magisk317.kit:xposed-contract:1.0.1")
    implementation("io.github.magisk317.kit:xposed-logging:1.0.1")
    implementation("io.github.magisk317.kit:xposed-runtime:1.0.1")
    implementation("io.github.magisk317.kit:xposed-diagnostics:1.0.1")
    val domainProjectPath = if (project.path.startsWith(":smscode-core:")) {
        ":smscode-core:domain"
    } else {
        ":domain"
    }
    val ruleProjectPath = if (project.path.startsWith(":smscode-core:")) {
        ":smscode-core:rule"
    } else {
        ":rule"
    }
    val runtimeContractProjectPath = if (project.path.startsWith(":smscode-core:")) {
        ":smscode-core:contract"
    } else {
        ":contract"
    }
    val verificationProjectPath = if (project.path.startsWith(":smscode-core:")) {
        ":smscode-core:verification"
    } else {
        ":verification"
    }
    implementation(project(domainProjectPath))
    implementation(project(ruleProjectPath))
    implementation(project(verificationProjectPath))
    api(project(runtimeContractProjectPath))
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.libsu.core)
    testImplementation(libs.mockk)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

// Standalone publication (see the root build): a host include must not get
// kit publications injected into its own project graph.
if (rootProject.name == "magisk-smscode-core") {
    apply(plugin = "magisk.maven.publish")
}
