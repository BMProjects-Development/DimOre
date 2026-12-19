package com.algorithmlx.dimore.init

//? if fabric {
import com.algorithmlx.dimore.ModId
import com.algorithmlx.dimore.init.Registry as DimOreRegistry
import com.algorithmlx.dimore.init.config.DimOreConfigManager
import com.algorithmlx.dimore.util.OreCatalog
import com.algorithmlx.dimore.util.ResLoc
import com.algorithmlx.dimore.util.OreDimensionType
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import net.minecraft.world.level.block.Block
import com.algorithmlx.dimore.util.OrePlacementConfig
import com.algorithmlx.dimore.util.OreGeneratorFactory
import net.fabricmc.fabric.api.event.registry.DynamicRegistrySetupCallback
//$ if >=26.3.0 'import net.minecraft.world.level.levelgen.feature.Feature' else 'import net.minecraft.world.level.levelgen.feature.ConfiguredFeature'
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature
import net.minecraft.world.level.levelgen.placement.PlacedFeature

object FabricFeatures {
    fun init() {
        DynamicRegistrySetupCallback.EVENT.register { regMgr ->
            //$ if >=26.3.0 'val confReg = regMgr.getOptional(Registries.FEATURE)' else 'val confReg = regMgr.getOptional(Registries.CONFIGURED_FEATURE)'
            val confReg = regMgr.getOptional(Registries.CONFIGURED_FEATURE)
            val placedReg = regMgr.getOptional(Registries.PLACED_FEATURE)

            if (!confReg.isPresent || !placedReg.isPresent) return@register

            registerFeatures(confReg.get(), placedReg.get())
        }
    }

    private fun registerFeatures(
        //$ if >=26.3.0 'cfReg: Registry<Feature>,' else 'cfReg: Registry<ConfiguredFeature<*, *>>,'
        cfReg: Registry<ConfiguredFeature<*, *>>,
        pfReg: Registry<PlacedFeature>
    ) {
        OreCatalog.generation(DimOreConfigManager.config).forEach { ore ->
            val block = BuiltInRegistries.BLOCK.get(ResLoc.fromNamespaceAndPath(ModId, ore.id))
                //$ if >1.21.1 '.orElseThrow().value()' else '//.orElseThrow().value()'
                .orElseThrow().value()

            createFeature(cfReg, pfReg, ore.id, block, ore.dimensionType, ore.settings)
        }

        DimOreRegistry.getPostBlocks().forEach { (id, block) ->
            val settings = block.generationSettings
            val generationConfig = settings.config

            val mcBlock = BuiltInRegistries.BLOCK.get(ResLoc.fromNamespaceAndPath(ModId, id))
                //$ if >1.21.1 '.orElseThrow().value()' else '//.orElseThrow().value()'
                .orElseThrow().value()

            createFeature(cfReg, pfReg, id, mcBlock, settings.asDimensionType(), generationConfig)
        }
    }

    private fun createFeature(
        //$ if >=26.3.0 'cfReg: Registry<Feature>,' else 'cfReg: Registry<ConfiguredFeature<*, *>>,'
        cfReg: Registry<ConfiguredFeature<*, *>>,
        pfReg: Registry<PlacedFeature>,
        id: String,
        block: Block,
        dimType: OreDimensionType,
        settings: OrePlacementConfig
    ) {
        val location = ResLoc.fromNamespaceAndPath(ModId, id)

        val configured = OreGeneratorFactory.createConfigured(dimType, block, settings.size)
        Registry.register(cfReg, location, configured)

        //$ if >=26.3.0 'val cfKey = ResourceKey.create(Registries.FEATURE, location)' else 'val cfKey = ResourceKey.create(Registries.CONFIGURED_FEATURE, location)'
        val cfKey = ResourceKey.create(Registries.CONFIGURED_FEATURE, location)
        val entry =
            //$ if >1.21.1 'cfReg.get(cfKey).orElseThrow()' else 'cfReg.getHolder(cfKey).orElseThrow()'
            cfReg.get(cfKey).orElseThrow()

        val placed = OreGeneratorFactory.createPlaced(entry, settings.count, settings.minHeight, settings.maxHeight)
        Registry.register(pfReg, location, placed)
    }
}
//?}
