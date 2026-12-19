import java.util.Properties

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        maven("https://plugins.gradle.org/m2/")
        maven("https://maven.kikugie.dev/releases")
        maven("https://maven.fabricmc.net/")
        maven("https://maven.architectury.dev")
        maven("https://maven.minecraftforge.net")
        maven("https://maven.neoforged.net/releases/")
    }

    val kotlinVersion: String by settings
    plugins {
        kotlin("jvm") version kotlinVersion
        kotlin("plugin.serialization") version kotlinVersion
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.10.1"
    id("gg.meza.stonecraft") version "1.15.14"
    id("org.gradle.toolchains.foojay-resolver-convention") version "1+"
}

stonecutter {
    kotlinController = true
    centralScript = "build.gradle.kts"

    shared {
        fun mc(version: String, vararg loaders: String) {
            for (it in loaders) version("$version-$it", version)
        }

        rootProject.projectDir.resolve("versions/dependencies")
            .listFiles().orEmpty()
            .filter { it.isFile && it.extension == "properties" }
            .sortedBy { it.name }
            .forEach { file ->
                val props = Properties()
                file.inputStream().use { props.load(it) }
                if (props.getProperty("build.ignore").toBoolean()) return@forEach
                val platforms = props.getProperty("mod.platforms").orEmpty()
                    .split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                require(platforms.isNotEmpty()) { "Missing mod.platforms in $file" }
                mc(file.nameWithoutExtension, *platforms.toTypedArray())
            }
    }

    create(rootProject)
}

val archivesName: String by settings
rootProject.name = archivesName
