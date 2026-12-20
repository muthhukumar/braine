// Weave (the design system) comes from GitHub Packages, or, with `weave.local=true` in local.properties,
// straight from the Weave sources (default ../weave, or set weave.dir). Published builds need the
// Weave packages token: gpr.key, WEAVE_PACKAGES_TOKEN, or ~/.config/weave/packages-token.
pluginManagement {
    val local = java.util.Properties().apply { file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) } }
    if (local.getProperty("weave.local") == "true") includeBuild((local.getProperty("weave.dir") ?: "../weave") + "/build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.pkg.github.com/muthhukumar/weave-android") {
            name = "Weave"
            credentials {
                username = providers.gradleProperty("gpr.user").orNull ?: System.getenv("GITHUB_ACTOR")
                password = providers.gradleProperty("gpr.key").orNull
                    ?: System.getenv("WEAVE_PACKAGES_TOKEN")
                    ?: java.io.File(System.getProperty("user.home"), ".config/weave/packages-token")
                        .takeIf { it.isFile }?.readText()?.trim()
                        ?.takeIf { it.isNotEmpty() }
            }
        }
    }
}

val local = java.util.Properties().apply { file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) } }
val weaveLocal = local.getProperty("weave.local") == "true"
val weaveDir = local.getProperty("weave.dir") ?: "../weave"
/** The Weave release this app builds against. One line to upgrade. */
val weaveVersion = "0.5.0"

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://maven.pkg.github.com/muthhukumar/weave-android") {
            name = "Weave"
            credentials {
                username = providers.gradleProperty("gpr.user").orNull ?: System.getenv("GITHUB_ACTOR")
                password = providers.gradleProperty("gpr.key").orNull
                    ?: System.getenv("WEAVE_PACKAGES_TOKEN")
                    ?: java.io.File(System.getProperty("user.home"), ".config/weave/packages-token")
                        .takeIf { it.isFile }?.readText()?.trim()
                        ?.takeIf { it.isNotEmpty() }
            }
        }
    }
    // Weave's catalog: the shared toolchain (AGP, Kotlin, Compose BOM, SDK levels) plus Weave itself.
    versionCatalogs {
        create("libs") {
            if (weaveLocal) from(files("$weaveDir/gradle/libs.versions.toml"))
            else from("com.muthukumar.weave:weave-catalog:$weaveVersion")
        }
    }
}

if (weaveLocal) {
    includeBuild(weaveDir) {
        dependencySubstitution {
            for (module in listOf("foundation", "components", "components-extended", "components-data", "testing")) {
                substitute(module("com.muthukumar.weave:weave-$module")).using(project(":$module"))
            }
            for (theme in File(weaveDir, "themes").listFiles().orEmpty().filter { it.isDirectory }.map { it.name }) {
                substitute(module("com.muthukumar.weave:weave-theme-$theme")).using(project(":themes:$theme"))
            }
        }
    }
}

rootProject.name = "Braine"
include(":app")
include(":themes:braine")
