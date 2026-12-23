plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvm()

    // The iOS companion embeds this extraction brain so a captured SMS gets
    // the same recordType/smsCode decisions as the Android agent. Framework
    // linking runs on macOS hosts only; Linux CI compiles the klib targets.
    iosArm64()
    iosSimulatorArm64()

    // The iOS companion links this as a static framework; the base name fixes
    // the Swift module name (see ios/scripts/macos_build_ipa.sh upstream).
    targets.withType<org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget> {
        binaries.framework {
            baseName = "SmsCodeRules"
            // The Gradle-facing name is isStatic (static is a Kotlin hard
            // keyword). binaryOptions has no binaryType key: the macOS link
            // warned "Unknown binary option" and silently stayed dynamic.
            // Static keeps the companion one signed binary: iDroid ad-hoc
            // signs only the main executable, so an embedded dynamic
            // framework would ship unsigned.
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            // Flow appears in the repository contract, so consumers see it transitively.
            api(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        jvmMain.dependencies {
            // The blacklist surface still borrows BlacklistMatchResult from the
            // verification contract; that coupling stays on the JVM side.
            // Dual shape: standalone, verification lives at :verification;
            // host include nests the whole kit under :smscode-core (mirrors
            // the path switches the other modules already do).
            api(
                project(
                    if (rootProject.name == "magisk-smscode-core") ":verification"
                    else ":smscode-core:verification",
                ),
            )
        }
    }
}

dependencies {
    // kotlin.test on the JVM rides JUnit 5; jupiter stays for jvmTest-only suites.
    add("jvmTestImplementation", kotlin("test-junit5"))
    add("jvmTestImplementation", libs.junit.jupiter)
    add("jvmTestRuntimeOnly", libs.junit.platform.launcher)
}

tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    useJUnitPlatform()
}

// Standalone publication (see the root build): a host include must not get
// kit publications injected into its own project graph.
if (rootProject.name == "magisk-smscode-core") {
    apply(plugin = "magisk.maven.publish")
}
