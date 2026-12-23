plugins {
    base
    // Versioned aliases, not versionless ids: standalone the catalog is the
    // only carrier of these plugin versions (the gitlink shape got them for
    // free from the host root's classpath). Every fleet host catalog defines
    // the same alias names, so these lines evaluate in both shapes.
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kotlin.parcelize) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.ksp) apply false
    // dev.detekt is not a magisk.* id, so the settings resolutionStrategy
    // stamps no version for it; the catalog alias carries one for the
    // self-host gate below.
    alias(libs.plugins.detekt) apply false
    // Marker only: magisk.maven.publish is applied per module under the
    // standalone gate, and its version comes from the magisk.* resolution in
    // settings. Applying it at the root would add nothing here, because this
    // root is an aggregator (no library plugin, no publication).
    id("magisk.maven.publish") apply false
}

// Standalone build (this repository's own settings) vs host include. The
// publication family, the kit-wide group pinning and the detekt self-host
// gate are the standalone build's jobs; under a host include the host carries
// all three for these sources and an allprojects{} group here would rewrite
// the *host's* projects. Wave 3 retires the include path once the consumers
// depend on the published io.github.magisk317.kit:smscode-* artifacts.
val standalone = rootProject.name == "magisk-smscode-core"

if (standalone) {
    // The kit family group is pinned once here; the magisk.maven.publish
    // convention only names artifacts, never the family.
    group = "io.github.magisk317.kit"
    allprojects { group = "io.github.magisk317.kit" }

    // detekt self-hosting (Wave 3): while this kit was a gitlink every
    // consumer ran detekt over these sources with its own config (xinyi's
    // android-test selection even pinned :smscode-core:verification:detekt);
    // standalone, the kit CI must carry the gate or the coverage silently
    // disappears. Wiring follows the ui-kit Wave 2 recipe.
    val catalog = libs
    // Project-receiver on purpose: a plain local fun would re-apply every
    // call to the script's own receiver (the root) instead of the closure's
    // subproject, silently leaving the modules unanalysed while the build
    // stays green. The config path is pinned to the root either way.
    fun Project.configureKitDetekt() {
        apply(plugin = "dev.detekt")
        extensions.configure<dev.detekt.gradle.extensions.DetektExtension> {
            autoCorrect = true
            parallel = true
            buildUponDefaultConfig = false
            config.setFrom(files("${rootProject.projectDir}/config/detekt/detekt.yml"))
        }
        dependencies {
            "detektPlugins"(catalog.detekt.rules.ktlint)
        }
        // detekt derives --jvm-target only from a KotlinJvmCompile task it can
        // see; AGP's built-in Kotlin exposes none, so pin the analysis target
        // to the bytecode this project emits (detekt's bundled rules allow
        // targets up to 28).
        tasks.withType<dev.detekt.gradle.Detekt>().configureEach {
            jvmTarget.set(catalog.versions.javaBytecode.get())
        }
        tasks.withType<dev.detekt.gradle.DetektCreateBaselineTask>().configureEach {
            jvmTarget.set(catalog.versions.javaBytecode.get())
        }
    }
    subprojects {
        pluginManager.withPlugin("com.android.library") { configureKitDetekt() }
        pluginManager.withPlugin("org.jetbrains.kotlin.jvm") { configureKitDetekt() }
        pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") { configureKitDetekt() }
        // AGP unit-test tasks default to JUnit4 discovery and the modules'
        // suites are Jupiter; the hosts wire the platform for the gitlink
        // shape through their own root-level test conventions, so the
        // standalone build carries it here (otherwise AGP 9's
        // failOnNoDiscoveredTests guard reports the Jupiter suites as empty).
        tasks.withType<Test>().configureEach {
            useJUnitPlatform()
        }
    }
}

val boundaryModuleNames = listOf("domain", "rule", "contract", "verification", "runtime", "verification-runtime", "hook")

val runtimeDependencyViolations = objects.listProperty(String::class.java)
gradle.projectsEvaluated {
    val independentModules = listOf("runtime", "verification-runtime")
    runtimeDependencyViolations.set(independentModules.flatMap { moduleName ->
        val moduleProject = project.childProjects.getValue(moduleName)
        val forbiddenModule = independentModules.single { it != moduleName }
        moduleProject.configurations.flatMap { configuration ->
            configuration.dependencies.withType(org.gradle.api.artifacts.ProjectDependency::class.java)
                .filter { it.path == "${moduleProject.path.substringBeforeLast(':')}:$forbiddenModule" }
                .map { "$moduleName must not depend on $forbiddenModule" }
        }
    }.distinct())
}

val verifyModuleBoundaries = tasks.register("verifyModuleBoundaries") {
    group = "verification"
    description = "Verify pure Kotlin/JVM and Android module ownership boundaries."

    val moduleRoot = project.layout.projectDirectory.asFile
    // Capture the property itself, not the Kotlin DSL script that owns its getter.
    val dependencyViolations = runtimeDependencyViolations
    inputs.property("runtimeDependencyViolations", dependencyViolations)
    inputs.files(
        boundaryModuleNames.flatMap { moduleName ->
            listOf(
                moduleRoot.resolve("$moduleName/build.gradle.kts"),
                fileTree(moduleRoot.resolve("$moduleName/src")) { include("**/*.kt") },
            )
        },
    )

    doLast {
        val pureJvmModules = listOf("domain", "rule", "contract", "verification")
        val androidModules = listOf("runtime", "verification-runtime", "hook")
        val violations = mutableListOf<String>()
        val androidImport = Regex("""^\s*import\s+(android|androidx)\.""")
        val forbiddenPurePluginMarkers = listOf(
            "magisk.android.",
            "com.android.library",
            "org.jetbrains.kotlin.android",
        )
        val forbiddenPureDependencyMarkers = listOf(
            "libs.androidx.",
            "project(\":runtime\")",
            "project(\":hook\")",
            "project(\":verification-runtime\")",
            "project(\":smscode-core:runtime\")",
            "project(\":smscode-core:hook\")",
            "project(\":smscode-core:verification-runtime\")",
        )

        pureJvmModules.forEach { moduleName ->
            val moduleDir = moduleRoot.resolve(moduleName)
            val buildFile = moduleDir.resolve("build.gradle.kts")
            val buildText = buildFile.readText()

            // `rule` is Kotlin Multiplatform for the iOS companion (jvm() + ios
            // targets). KMP is Android-free, so it satisfies the same pure-module
            // boundary; Android plugins, dependencies and imports stay forbidden.
            val purePluginApplied = buildText.contains("id(\"magisk.kotlin.library\")") ||
                (moduleName == "rule" && buildText.contains("alias(libs.plugins.kotlin.multiplatform)"))
            if (!purePluginApplied) {
                violations += "$moduleName must apply magisk.kotlin.library"
            }
            (forbiddenPurePluginMarkers + forbiddenPureDependencyMarkers).forEach { marker ->
                if (buildText.contains(marker)) {
                    violations += "$moduleName/build.gradle.kts contains forbidden boundary marker: $marker"
                }
            }

            moduleDir.resolve("src").walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .forEach { sourceFile ->
                    sourceFile.useLines { lines ->
                        lines.forEachIndexed { index, line ->
                            if (androidImport.containsMatchIn(line)) {
                                violations +=
                                    "${sourceFile.relativeTo(moduleRoot)}:${index + 1} imports Android from a pure JVM module"
                            }
                        }
                    }
                }
        }

        androidModules.forEach { moduleName ->
            val buildText = moduleRoot.resolve("$moduleName/build.gradle.kts").readText()
            if (!buildText.contains("id(\"magisk.android.library\")")) {
                violations += "$moduleName must apply magisk.android.library"
            }
        }

        violations += dependencyViolations.get()
        val verificationPackagePath = "src/main/java/io/github/magisk317/smscode/runtime/verification"
        if (moduleRoot.resolve("runtime/$verificationPackagePath").walkTopDown().any { it.isFile }) {
            violations += "Android verification execution belongs to verification-runtime"
        }
        if (!moduleRoot.resolve("verification-runtime/$verificationPackagePath").walkTopDown().any { it.extension == "kt" }) {
            violations += "verification-runtime must own Android verification execution"
        }

        if (violations.isNotEmpty()) {
            throw GradleException(
                "SmsCode module boundary violations:\n${violations.joinToString("\n")}",
            )
        }
    }
}

tasks.named("check") {
    dependsOn(verifyModuleBoundaries)
}
