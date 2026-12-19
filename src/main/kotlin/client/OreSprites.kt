package com.algorithmlx.dimore.client

import com.algorithmlx.dimore.LOGGER
import com.algorithmlx.dimore.ModId
import com.algorithmlx.dimore.init.Registry
import com.algorithmlx.dimore.init.config.DimOreConfigManager
import com.algorithmlx.dimore.util.OreCatalog
import com.algorithmlx.dimore.util.OreDefinition
import com.algorithmlx.dimore.util.OreTypes
import com.algorithmlx.dimore.util.ResLoc
import net.minecraft.client.renderer.texture.atlas.SpriteSource
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.server.packs.resources.Resource
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import java.awt.image.BufferedImage
import java.io.IOException

class OreSprites private constructor(
    private val manager: ResourceManager,
    private val output: SpriteSource.Output
) {
    private val images = mutableMapOf<ResLoc, BufferedImage>()
    private val paths = OverlayPaths(manager)

    companion object {
        @JvmStatic
        fun add(manager: ResourceManager, output: SpriteSource.Output) {
            val sprites = OreSprites(manager, output)
            OreCatalog.all(DimOreConfigManager.config).forEach { sprites.builtin(it) }
            Registry.getPostBlocks().forEach { (id, block) ->
                if (sprites.paths.hasOverride(id, true)) return@forEach
                val target = block.generationSettings.config.oreTarget
                val base = block.baseTexture.ifBlank { if (target.isBlock) target.from else "minecraft:stone" }
                val texture = OverlayPaths.base(base) ?: return@forEach
                sprites.register(id, texture, block.overlay)
            }
        }
    }

    private fun builtin(ore: OreDefinition) {
        if (paths.hasOverride(ore.id, false)) return
        val base = texture(ore.dimensionType.dimensionBlock())
        register(ore.id, base, ore.settings.overlay, ore)
    }

    private fun register(id: String, base: ResLoc, overlay: String, ore: OreDefinition? = null) {
        val sprite = ResLoc.fromNamespaceAndPath(ModId, "block/$id")
        val layer = paths.find(id, overlay, ore?.oreType?.name?.lowercase())
        try {
            val source = manager.getResourceOrThrow(base)
            if (layer == null && ore == null) {
                output.add(sprite, source)
                return
            }
            val png = if (layer != null) OreOverlay.layer(image(layer), image(base))
                else extract(requireNotNull(ore), base)
            output.add(sprite, Resource(source.source()) { png.inputStream() })
        } catch (error: IOException) {
            val fallback = ore?.let { texture(it.oreType.parentOreBlock()) } ?: base
            LOGGER.warn("Cannot compose {}, using {}", sprite, fallback, error)
            manager.getResource(fallback).ifPresent { output.add(sprite, it) }
        }
    }

    private fun extract(ore: OreDefinition, base: ResLoc): ByteArray {
        val original = texture(ore.oreType.parentOreBlock())
        val host = texture(if (ore.oreType == OreTypes.QUARTZ) Blocks.NETHERRACK else Blocks.STONE)
        return OreOverlay.compose(image(original), image(host), image(base))
    }

    private fun texture(block: Block): ResLoc {
        val key = BuiltInRegistries.BLOCK.getKey(block)
        return ResLoc.fromNamespaceAndPath(key.namespace, "textures/block/${key.path}.png")
    }

    private fun image(id: ResLoc): BufferedImage = images.getOrPut(id) {
        manager.getResourceOrThrow(id).open().use { OreOverlay.read(it) }
    }
}
