package com.algorithmlx.dimore.init.resource

import com.algorithmlx.dimore.LOGGER
import com.algorithmlx.dimore.ModId
import com.algorithmlx.dimore.util.ResLoc
//$ if >=26.3.0 'import net.minecraft.server.packs.AbstractPackMetadataResources' else 'import net.minecraft.server.packs.AbstractPackResources'
import net.minecraft.server.packs.AbstractPackResources
import net.minecraft.server.packs.PackLocationInfo
import net.minecraft.server.packs.PackResources
import net.minecraft.server.packs.PackType
import net.minecraft.server.packs.resources.IoSupplier
import java.io.File
import java.io.InputStream

//$ if >=26.3.0 'class DimOreResourcePack(location: PackLocationInfo, private val defaults: Boolean) : AbstractPackMetadataResources(location), PackResources {' else 'class DimOreResourcePack(location: PackLocationInfo, private val defaults: Boolean) : AbstractPackResources(location) {'
class DimOreResourcePack(location: PackLocationInfo, private val defaults: Boolean) : AbstractPackResources(location) {
    private val targetPath = File("config/$ModId/client/")
    private val models by lazy(CustomModels::create)
    private val generatedData by lazy(MiningTags::create)

    init {
        if (!targetPath.exists()) {
            targetPath.mkdirs()
            LOGGER.info("Created client resource directory")
        }
    }

    override fun getRootResource(vararg path: String): IoSupplier<InputStream>? = null

    override fun getResource(type: PackType, location: ResLoc): IoSupplier<InputStream>? {
        if (location.namespace != ModId) return null

        if (defaults) return if (type == PackType.CLIENT_RESOURCES) models[location] else null

        if (type == PackType.SERVER_DATA) {
            return generatedData[location]?.let { bytes -> IoSupplier { bytes.inputStream() } }
        }

        val fileName = ClientResourcePaths.fileName(location.path) ?: return null
        val target = targetPath.resolve(fileName)

        return if (target.isFile) IoSupplier { target.inputStream() } else null
    }

    override fun listResources(
        type: PackType,
        namespace: String,
        directory: String,
        output: PackResources.ResourceOutput
    ) {
        if (namespace != ModId) return
        if (defaults) {
            if (type == PackType.CLIENT_RESOURCES) {
                models.filterKeys { it.path.startsWith(directory) }.forEach { (id, data) -> output.accept(id, data) }
            }
            return
        }

        if (type == PackType.SERVER_DATA) {
            generatedData
                .filterKeys { it.path.startsWith(directory) }
                .forEach { (location, bytes) -> output.accept(location) { bytes.inputStream() } }
            return
        }

        targetPath.listFiles()
            ?.asSequence()
            ?.filter { it.isFile && !it.name.startsWith("_") }
            ?.forEach { file ->
                val resourcePath = ClientResourcePaths.resourcePath(file.name) ?: return@forEach

                if (resourcePath.startsWith(directory)) {
                    output.accept(ResLoc.parse("$ModId:$resourcePath")) { file.inputStream() }
                }
            }
    }

    override fun getNamespaces(type: PackType): Set<String> =
        if (defaults && type != PackType.CLIENT_RESOURCES) emptySet() else setOf(ModId)

    override fun close() {}
}
