package com.algorithmlx.dimore.client

import com.algorithmlx.dimore.ModId
import com.algorithmlx.dimore.init.resource.CustomModels
import com.algorithmlx.dimore.util.ResLoc
import net.minecraft.server.packs.resources.ResourceManager

class OverlayPaths(private val manager: ResourceManager) {
    fun hasOverride(id: String, custom: Boolean): Boolean {
        if (manager.getResource(local("textures/block/$id.png")).isPresent) return true
        return listOf("models/block/$id.json", "blockstates/$id.json").any { path ->
            val stack = manager.getResourceStack(local(path))
            if (custom) stack.any { it.sourcePackId() != CustomModels.PACK_ID }
            else stack.size > 1
        }
    }

    fun find(id: String, configured: String, shared: String?): ResLoc? =
        sequenceOf(configured.trim(), id, shared)
            .filterNotNull()
            .filter { it.isNotBlank() }
            .distinct()
            .mapNotNull { overlay(it) }
            .firstOrNull { manager.getResource(it).isPresent }

    private fun local(path: String) = ResLoc.fromNamespaceAndPath(ModId, path)

    private fun overlay(value: String): ResLoc? {
        val name = value.removeSuffix(".png")
        val namespace = name.substringBefore(':', ModId)
        val path = name.substringAfter(':').removePrefix("textures/")
        val texture = if (path.startsWith("block/")) path else "block/overlay/$path"
        return ResLoc.tryParse("$namespace:textures/$texture.png")
    }

    companion object {
        fun base(value: String): ResLoc? {
            val id = ResLoc.tryParse(value.removeSuffix(".png")) ?: return null
            val name = id.path.removePrefix("textures/").removePrefix("block/")
            return ResLoc.fromNamespaceAndPath(id.namespace, "textures/block/$name.png")
        }
    }
}
