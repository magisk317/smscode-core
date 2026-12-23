plugins {
    id("magisk.android.library")
}

android {
    namespace = "io.github.magisk317.smscode.hook.core"
}

dependencies {
    api("io.github.magisk317.kit:xposed-contract:1.0.1")
    val runtimeContractProjectPath = if (project.path.startsWith(":smscode-core:")) {
        ":smscode-core:contract"
    } else {
        ":contract"
    }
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
    val runtimeProjectPath = if (project.path.startsWith(":smscode-core:")) {
        ":smscode-core:runtime"
    } else {
        ":runtime"
    }
    val verificationProjectPath = if (project.path.startsWith(":smscode-core:")) {
        ":smscode-core:verification"
    } else {
        ":verification"
    }
    val verificationRuntimeProjectPath = if (project.path.startsWith(":smscode-core:")) {
        ":smscode-core:verification-runtime"
    } else {
        ":verification-runtime"
    }
    api(project(runtimeContractProjectPath))
    implementation(project(domainProjectPath))
    implementation(project(ruleProjectPath))
    implementation(project(runtimeProjectPath))
    implementation(project(verificationRuntimeProjectPath))
    implementation(project(verificationProjectPath))
    // xposed-kit deps are literal coordinates (artifact-first Wave 1): hosts own
    // the version catalog and carry the kit package registry (anonymous read).
    api("io.github.magisk317.kit:xposed-kit:1.0.1")
    api("io.github.magisk317.kit:xposed-runtime:1.0.1")
    api("io.github.magisk317.kit:xposed-capability:1.0.1")
    compileOnly(libs.libxposed.api)
    compileOnly(libs.androidx.annotation)
    testImplementation(libs.libxposed.api)
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockk)
    testRuntimeOnly(libs.junit.platform.launcher)
}

// Standalone publication (see the root build): a host include must not get
// kit publications injected into its own project graph.
if (rootProject.name == "magisk-smscode-core") {
    apply(plugin = "magisk.maven.publish")
}
