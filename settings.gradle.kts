rootProject.name = "surf-new-year"

pluginManagement {
    repositories {
        gradlePluginPortal()
        maven("https://reposilite.slne.dev/releases/") { name = "maven-public" }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
    id("dev.slne.surf.api.gradle.settings") version "+"
}

include("surf-new-year-api")
include("surf-new-year-core")
include("surf-new-year-core:surf-new-year-core-client")
include("surf-new-year-paper")
include("surf-new-year-microservice")
