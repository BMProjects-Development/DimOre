package com.algorithmlx.dimore.init

import com.algorithmlx.dimore.ModId
import com.algorithmlx.dimore.init.config.ConfigManager
import kotlinx.serialization.decodeFromString
import java.io.File

object ConfigFiles {
    inline fun <reified T> load(folder: String): Map<String, T> {
        val directory = File("config/$ModId/$folder")
        directory.mkdirs()
        return directory.listFiles().orEmpty()
            .filter { it.isFile && it.extension == "json" && !it.name.startsWith("_") }
            .sortedBy { it.name }
            .associate { "custom.${it.nameWithoutExtension}" to ConfigManager.json.decodeFromString<T>(it.readText()) }
    }
}
