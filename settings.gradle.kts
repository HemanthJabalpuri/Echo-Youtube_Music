pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

@Suppress("UnstableApiUsage")
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven {
            url = uri("https://jitpack.io")
            content {
                excludeGroup("dev.toastbits")
            }
        }
        maven { url = uri("https://maven.syk.sh/releases") }
    }
}

rootProject.name = "Youtube Music Extension"
include(":app")
include(":ext")
include(":kmpresources-local")
project(":kmpresources-local").projectDir = file("kmpresources-build")
