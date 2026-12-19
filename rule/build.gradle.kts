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
            // static = true is a Kotlin hard keyword; the new KGP API carries
            // the choice as a binary option. A static framework keeps the
            // companion a single-binary ipa (iDroid ad-hoc-signs only the
            // main executable, so embedded dynamic libraries would stay
            // unsigned and be rejected by dyld).
            binaryOptions["binaryType"] = "STATIC_FRAMEWORK"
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
            api(project(":smscode-core:verification"))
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
