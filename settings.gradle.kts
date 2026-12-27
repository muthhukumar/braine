// Weave (the design system) is built from the checkout beside this repo (../weave, or weave.dir in
// local.properties) when that directory exists, or when local.properties says weave.local=true.
// Set weave.local=false to use the published Weave packages from GitHub Packages instead; that
// needs a token: gpr.key, WEAVE_PACKAGES_TOKEN, or ~/.config/weave/packages-token.
pluginManagement {
    val local = java.util.Properties().apply { file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) } }
    val dir = local.getProperty("weave.dir") ?: "../weave"
    val localBuild = local.getProperty("weave.local")?.toBoolean() ?: file(dir).isDirectory
    if (localBuild) includeBuild("$dir/build-logic")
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
val weaveDir = local.getProperty("weave.dir") ?: "../weave"
val weaveLocal = local.getProperty("weave.local")?.toBoolean() ?: file(weaveDir).isDirectory
/** The Weave release this app builds against when no local checkout is present. One line to upgrade. */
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
            val weaveSettings = File(weaveDir, "settings.gradle.kts").takeIf { it.isFile }?.readText().orEmpty()
            val weaveThemes = Regex(""":themes:([A-Za-z0-9_-]+)""").findAll(weaveSettings).map { it.groupValues[1] }.toSet()
            for (theme in weaveThemes) {
                substitute(module("com.muthukumar.weave:weave-theme-$theme")).using(project(":themes:$theme"))
            }
        }
    }
}

rootProject.name = "Braine"
include(":app")
include(":themes:braine")
