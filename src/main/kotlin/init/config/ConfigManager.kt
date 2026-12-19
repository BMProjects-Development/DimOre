package com.algorithmlx.dimore.init.config

import kotlinx.serialization.KSerializer
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.*
import kotlinx.serialization.serializer
import java.io.File
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

@OptIn(ExperimentalSerializationApi::class)
object ConfigManager {
    val json = Json {
        prettyPrint = true
        prettyPrintIndent = "  "

        ignoreUnknownKeys = true
        encodeDefaults = false

        allowComments = true
        allowTrailingComma = true
    }

    private val fullJson = Json(json) {
        encodeDefaults = true
    }

    inline fun <reified T : Any> saveOrLoad(file: File, defaults: T): T =
        saveOrLoad(file, defaults, serializer())

    inline fun <reified T : Any> saveOrLoad(cache: MutableMap<String, Any>, file: File, defaults: T): T =
        saveOrLoad(cache, file, defaults, serializer())

    fun <T : Any> saveOrLoad(file: File, defaults: T, serializer: KSerializer<T>): T {
        if (!file.exists()) {
            createConfig(file, defaults, defaults, serializer)
            return defaults
        }

        return try {
            json.decodeFromString(serializer, file.readText())
        } catch (e: SerializationException) {
            recoverBrokenConfig(file, defaults, serializer, e)
        } catch (e: IOException) {
            recoverBrokenConfig(file, defaults, serializer, e)
        }
    }

    fun <T : Any> saveOrLoad(
        cache: MutableMap<String, Any>,
        file: File,
        defaults: T,
        serializer: KSerializer<T>
    ): T {
        val value = saveOrLoad(file, defaults, serializer)

        replaceCache(cache, value, serializer)

        return value
    }

    inline fun <reified T : Any> regenerate(file: File, config: T, defaults: T) {
        regenerate(file, config, defaults, serializer())
    }

    inline fun <reified T : Any> regenerate(
        cache: MutableMap<String, Any>,
        file: File,
        config: T,
        defaults: T
    ) {
        regenerate(cache, file, config, defaults, serializer())
    }

    fun <T : Any> regenerate(file: File, config: T, defaults: T, serializer: KSerializer<T>) {
        createConfig(file, config, defaults, serializer)
    }

    fun <T : Any> regenerate(
        cache: MutableMap<String, Any>,
        file: File,
        config: T,
        defaults: T,
        serializer: KSerializer<T>
    ) {
        createConfig(file, config, defaults, serializer)

        replaceCache(cache, config, serializer)
    }

    private fun <T : Any> createConfig(file: File, config: T, defaults: T, serializer: KSerializer<T>) {
        val currentElement = fullJson.encodeToJsonElement(serializer, config)
        val defaultsElement = fullJson.encodeToJsonElement(serializer, defaults)

        val originalJson = fullJson.encodeToString(JsonElement.serializer(), currentElement)
        val commentedJson = ConfigComments.injectComments(originalJson, serializer.descriptor, currentElement, defaultsElement)

        writeAtomically(file, commentedJson)
    }

    private fun <T : Any> recoverBrokenConfig(
        file: File,
        defaults: T,
        serializer: KSerializer<T>,
        cause: Exception
    ): T {
        cause.printStackTrace()

        val source = file.toPath().toAbsolutePath()
        val backup = source.resolveSibling("${file.name}.broken-${System.currentTimeMillis()}")

        Files.copy(source, backup)
        createConfig(file, defaults, defaults, serializer)

        return defaults
    }

    private fun writeAtomically(file: File, content: String) {
        val target = file.toPath().toAbsolutePath()
        val parent = target.parent

        Files.createDirectories(parent)

        val temporary = Files.createTempFile(parent, ".${file.name}.", ".tmp")

        try {
            Files.writeString(temporary, content, StandardCharsets.UTF_8)

            try {
                Files.move(
                    temporary,
                    target,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(temporary)
        }
    }

    private fun <T> replaceCache(cache: MutableMap<String, Any>, config: T, serializer: KSerializer<T>) {
        val jsonObject = fullJson.encodeToJsonElement(serializer, config)

        cache.clear()
        cache.putAll(flatten(jsonObject))
    }

    @JvmStatic
    fun isEnabled(cache: Map<String, Any>, key: String): Boolean = cache[key] as? Boolean ?: true

    @JvmStatic
    fun getInt(cache: Map<String, Any>, key: String): Int = (cache[key] as? Number)?.toInt() ?: 0

    fun flatten(element: JsonElement, prefix: String = ""): Map<String, Any> {
        val result = mutableMapOf<String, Any>()

        fun visit(current: JsonElement, path: String) {
            when (current) {
                JsonNull -> Unit

                is JsonObject -> current.forEach { (key, value) ->
                    val childPath = if (path.isEmpty()) key else "$path.$key"
                    visit(value, childPath)
                }

                is JsonArray -> current.forEachIndexed { index, value ->
                    val childPath = if (path.isEmpty()) "[$index]" else "$path[$index]"
                    visit(value, childPath)
                }

                is JsonPrimitive -> result[path] = when {
                    current.isString -> current.content
                    current.booleanOrNull != null -> current.boolean
                    current.intOrNull != null -> current.int
                    current.longOrNull != null -> current.long
                    current.doubleOrNull != null -> current.double
                    else -> current.content
                }
            }
        }

        visit(element, prefix)

        return result
    }
}
