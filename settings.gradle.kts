import org.gradle.api.initialization.resolve.RepositoriesMode

// Artifact-first Wave 3: magisk-smscode-core builds and publishes standalone.
// The magisk.* convention plugins resolve as artifacts from the
// magisk-build-logic project's GitLab Maven package registry (public project;
// anonymous reads need no credentials). -PbuildLogicSource=true restores the
// composite build over a manual clone of shared/magisk-build-logic placed at
// build-logic/ for build-logic-side development; -PbuildLogicVersion pins a
// different artifact version for smoke tests. Consumers stop including these
// modules in their own builds and depend on the published
// io.github.magisk317.kit:smscode-* artifacts.
pluginManagement {
    // Read inside the block on purpose: pluginManagement is evaluated before
    // the rest of the settings script, so script-level vals are out of scope.
    val buildLogicSource = providers.gradleProperty("buildLogicSource").orNull?.toBoolean() == true
    val buildLogicVersion = providers.gradleProperty("buildLogicVersion").getOrElse("1.2.0")
    if (buildLogicSource) {
        includeBuild("build-logic")
    } else {
        repositories {
            // GitLab Maven package registry of magisk3171/shared/magisk-build-logic.
            maven("https://gitlab.com/api/v4/projects/83955125/packages/maven")
        }
        resolutionStrategy {
            eachPlugin {
                if (requested.id.id.startsWith("magisk.")) {
                    useVersion(buildLogicVersion)
                }
            }
        }
    }
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // The Wave 1 kit artifacts (io.github.magisk317.kit:xposed-*) live in
        // magisk-xposed-kit's package registry (public project, anonymous
        // read). Under the gitlink shape each host carried this repository;
        // standalone, this build is its own host.
        maven("https://gitlab.com/api/v4/projects/83955135/packages/maven") {
            name = "XposedKitRegistry"
            content {
                includeGroup("io.github.magisk317.kit")
            }
        }
        maven("https://jitpack.io") {
            name = "JitPack"
            content {
                includeGroupByRegex("com\\.github\\..*")
            }
        }
    }
}

rootProject.name = "magisk-smscode-core"
include(
    ":contract",
    ":db",
    ":domain",
    ":hook",
    ":rule",
    ":runtime",
    ":verification",
    ":verification-runtime",
)
