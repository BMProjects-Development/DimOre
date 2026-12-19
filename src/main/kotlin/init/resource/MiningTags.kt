package com.algorithmlx.dimore.init.resource

import com.algorithmlx.dimore.ModId
import com.algorithmlx.dimore.init.Registry
import com.algorithmlx.dimore.init.config.ConfigManager
import com.algorithmlx.dimore.init.config.DimOreConfigManager
import com.algorithmlx.dimore.init.config.MiningConfiguration
import com.algorithmlx.dimore.init.config.MiningLevel
import com.algorithmlx.dimore.init.config.MiningTool
import com.algorithmlx.dimore.util.OreCatalog
import com.algorithmlx.dimore.util.ResLoc
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

object MiningTags {
    fun create(): Map<ResLoc, ByteArray> {
        val configuredBlocks = buildList<Pair<String, MiningConfiguration>> {
            OreCatalog.all(DimOreConfigManager.config).forEach { ore ->
                add("$ModId:${ore.id}" to ore.settings)
            }

            Registry.getPostBlocks().forEach { (id, block) ->
                block.mining?.let { add("$ModId:$id" to it) }
            }
        }

        val tags = mutableMapOf<String, MutableSet<String>>()

        MiningTool.entries.forEach { tags[it.tagPath] = linkedSetOf() }
        MiningLevel.entries.mapNotNull { it.tagPath }.forEach { tags[it] = linkedSetOf() }

        configuredBlocks.forEach { (blockId, mining) ->
            tags.getOrPut(mining.tool.tagPath, ::linkedSetOf).add(blockId)
            mining.toolLevel.tagPath?.let { tag ->
                tags.getOrPut(tag, ::linkedSetOf).add(blockId)
            }
        }

        return buildMap {
            tags.forEach { (tagPath, blockIds) ->
                val bytes = encodeTag(blockIds)

                listOf("tags/block", "tags/blocks").forEach { tagDirectory ->
                    val location = ResLoc.fromNamespaceAndPath(ModId, "$tagDirectory/$tagPath.json")
                    put(location, bytes)
                }
            }
        }
    }

    private fun encodeTag(blockIds: Set<String>): ByteArray {
        val json = JsonObject(
            mapOf(
                "replace" to JsonPrimitive(false),
                "values" to JsonArray(blockIds.sorted().map(::JsonPrimitive))
            )
        )
        return ConfigManager.json
            .encodeToString(JsonObject.serializer(), json)
            .toByteArray(Charsets.UTF_8)
    }
}
