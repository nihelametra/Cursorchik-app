pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // Try the mirror first for the pinned Kotlin build artifacts that failed to download from Maven Central.
        maven("https://cache-redirector.jetbrains.com/repo.maven.apache.org/maven2/") {
            name = "JetBrainsMavenCentralMirror"
            content {
                includeVersion("org.jetbrains.kotlin", "kotlin-build-tools-impl", "2.2.10")
                includeVersion("org.jetbrains.kotlin", "kotlin-compiler-embeddable", "2.2.10")
                includeVersion("org.jetbrains.kotlinx", "kotlinx-coroutines-core-jvm", "1.8.0")
            }
        }
        google()
        mavenCentral()
    }
}

rootProject.name = "Cursorchik"
include(":app")
