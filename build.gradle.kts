import gg.meza.stonecraft.mod
import me.modmuss50.mpp.ReleaseType

val publishType = if (mod.hasProp("build.release_type")) mod.prop("build.release_type") else null
val kotlinVersion = rootProject.property("kotlinVersion") as String
val supportedMinecraft = buildList {
    add(mod.minecraftVersion)
    if (mod.hasProp("minecraft_version.additional")) {
        addAll(mod.prop("minecraft_version.additional").split(','))
    }
}.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    .sortedBy { version -> version.split('.').joinToString(".") { it.padStart(10, '0') } }

plugins {
    id("gg.meza.stonecraft")
    kotlin("jvm")
    kotlin("plugin.serialization")
}

repositories {
    mavenCentral()
    maven("https://repo.nyon.dev/releases")
}

loom {
    mods {
        maybeCreate("main").sourceSet("main")
    }
}

dependencies {
    if (mod.isFabric) {
        val flkVersion = mod.prop("mod.depend.flk_version")

        implementMod("net.fabricmc:fabric-language-kotlin:$flkVersion+kotlin.$kotlinVersion")
    } else {
        val klfVersion = mod.prop("mod.depend.klf_version")
        val klfLoaderVersion = mod.prop("mod.depend.klf_loader_version")
        implementation("dev.nyon:KotlinLangForge:$klfVersion-k$kotlinVersion-$klfLoaderVersion+neoforge")
    }
}

modSettings {
    val replaces = mutableMapOf(
        "fabric_loader" to mod.prop("loader_version"), "java_version" to java.toolchain.languageVersion.get().toString(),
        "fabric_minecraft_versions" to supportedMinecraft.joinToString("\",\""),
        "neoforge_minecraft_versions" to supportedMinecraft.joinToString(",") { "[$it]" },
        "fabric_api" to mod.prop("fabric_version"),
        "flk_version" to "${mod.prop("mod.depend.flk_version")}+kotlin.$kotlinVersion",
        "neoforge_version" to mod.prop("neoforge_version"), "klf_version" to mod.prop("mod.depend.klf_version")
    )
    variableReplacements.putAll(replaces)
}

publishMods {
    val dependType = when {
        mod.isForge -> "forge"
        mod.isNeoforge -> "neoforge"
        else -> "fabric"
    }

    val likeProject = when {
        mod.isForgeLike -> "forgelike"
        else -> "fabriclike"
    }

    val publishingDisabled =
        mod.hasProp("build.no_publish")
            && (mod.prop("build.no_publish") == "true"
            || mod.prop("build.no_publish") == dependType
            || mod.prop("build.no_publish") == likeProject)

    if (publishingDisabled) {
        println("Publishing disabled. Skipping...")
        tasks.matching {
            it.name == "publishMods" || it.name == "publishModrinth" || it.name == "publishCurseforge"
        }.configureEach {
            enabled = false
        }
        return@publishMods
    }

    dryRun = false
    changelog = rootProject.file("CHANGELOG.md").readText()
    type = when (publishType?.lowercase()) {
        "alpha" -> ReleaseType.ALPHA
        "beta" -> ReleaseType.BETA
        else -> ReleaseType.STABLE
    }

    displayName = "[${mod.loader}-${mod.minecraftVersion}] ${mod.name} (v.${mod.version})"
    version = "${mod.loader}-${mod.version}+mc${mod.minecraftVersion}"
    modLoaders.set(listOf(mod.loader))

    val modrinthProject: String? = if (mod.hasProp("publish.modrinth.project_id")) mod.prop("publish.modrinth.project_id") else null
    val modrinthToken = System.getenv("MODRINTH_TOKEN")

    val curseProject: String? = if (mod.hasProp("publish.curseforge.project_id")) mod.prop("publish.curseforge.project_id") else null
    val curseToken = System.getenv("CURSEFORGE_TOKEN")

    if (modrinthToken != null && modrinthProject != null) modrinth {
        projectId = modrinthProject
        accessToken = modrinthToken

        if (mod.hasProp("publish.modrinth.$dependType.depends")) {
            val depends = mod.prop("publish.modrinth.$dependType.depends").split(',')
            requires(*depends.toTypedArray())
        }

        minecraftVersions.set(supportedMinecraft)
    }

    if (curseToken != null && curseProject != null) curseforge {
        projectId = curseProject
        accessToken = curseToken
        client = true
        server = true

        if (mod.hasProp("publish.curseforge.$dependType.depends")) {
            val depends = mod.prop("publish.curseforge.$dependType.depends").split(',')
            requires(*depends.toTypedArray())
        }

        minecraftVersions.set(supportedMinecraft)
    }
}

fun DependencyHandlerScope.implementMod(dependencyNotation: Any) {
    if (stonecutter.eval(mod.minecraftVersion, ">=26.1.0"))
        implementation(dependencyNotation)
    else "modImplementation"(dependencyNotation)
}
