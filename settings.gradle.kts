@file:Suppress("UnstableApiUsage")
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)

    repositories {
        google()
        mavenCentral()
        maven { 
            url = uri("https://jitpack.io") 
            content {
                includeGroup("com.github.nyxiereal.glyphmind")
                includeGroup("com.github.MetrolistGroup")
                includeGroup("com.github.MetrolistGroup.innertubex")
                includeGroup("com.github.MetrolistGroup.quackjs")
                includeGroup("com.github.PhilJay")
                includeGroup("com.github.yalantis")
            }
        }
    }
}

// plugins {
//     id("org.gradle.toolchains.foojay-resolver-convention") version("0.10.0")
// }

rootProject.name = "AvidTune"
include(":app")
include(":innertube")
include(":kugou")
include(":lrclib")
include(":kizzy")
include(":material-color-utilities")
include(":betterlyrics")
include(":paxsenix")
include(":simpmusic")
include(":jiosaavn")