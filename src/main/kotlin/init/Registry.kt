package com.algorithmlx.dimore.init

import com.algorithmlx.dimore.ModId
import com.algorithmlx.dimore.block.DimensionalOreBlock
import com.algorithmlx.dimore.block.DimensionalRedstoneOre
import com.algorithmlx.dimore.block.NamedExperienceBlock
import com.algorithmlx.dimore.block.NamedRedstoneBlock
import com.algorithmlx.dimore.init.post.PostBlock
import com.algorithmlx.dimore.init.config.DimOreConfigManager
import com.algorithmlx.dimore.init.resource.DimOrePackSource
import com.algorithmlx.dimore.item.NamedBlockItem
import com.algorithmlx.dimore.util.OreDimensionType
import com.algorithmlx.dimore.util.OreDimensionTypes
import com.algorithmlx.dimore.util.OreCatalog
import com.algorithmlx.dimore.util.OreType
import com.algorithmlx.dimore.util.OreTypes
import com.algorithmlx.dimore.util.ResLoc
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceKey
import net.minecraft.world.item.Item
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.server.packs.resources.SimplePreparableReloadListener
import net.minecraft.util.profiling.ProfilerFiller
//? if neoforge {
/*import com.algorithmlx.dimore.worldgen.DimOreModifier
import net.minecraft.core.Holder
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.common.NeoForge
//? if >=1.21.4 {
import net.neoforged.neoforge.event.AddServerReloadListenersEvent as AddReloadListenerEvent
//?} else {
/*import net.neoforged.neoforge.event.AddReloadListenerEvent
*///?}
import net.neoforged.neoforge.event.AddPackFindersEvent
import net.neoforged.neoforge.registries.DeferredBlock
import net.neoforged.neoforge.registries.DeferredRegister
import net.neoforged.neoforge.registries.NeoForgeRegistries
import java.util.function.Supplier
*///?} elif fabric {
//$ if >=1.21.9 'import net.fabricmc.fabric.api.resource.v1.ResourceLoader' else 'import net.fabricmc.fabric.api.resource.ResourceManagerHelper as ResourceLoader'
import net.fabricmc.fabric.api.resource.v1.ResourceLoader
import net.minecraft.core.Registry
import net.minecraft.server.packs.PackType
//? if <1.21.9 {
/*import net.minecraft.server.packs.resources.PreparableReloadListener
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor
*///?}
//?}

object Registry {
    private val postBlocks = mutableMapOf<String, PostBlock>()
    //? if neoforge {
    /*private val blockRegistry = DeferredRegister.createBlocks(ModId)
    private val itemRegistry = DeferredRegister.createItems(ModId)
    private val biomeModifierSerializers = DeferredRegister.create(NeoForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, ModId)
    val blockHolders = mutableMapOf<String, Holder<Block>>()
    *///?}

    //$ if forgeLike 'fun init(bus: IEventBus) {' else 'fun init() {'
    fun init() {
        //? if forgeLike {
        /*blockRegistry.register(bus)
        itemRegistry.register(bus)
        biomeModifierSerializers.register(bus)
        bus.addListener { event: AddPackFindersEvent -> event.addRepositorySource(DimOrePackSource) }
        *///?}
        
        registerOres()
        if (DimOreConfigManager.config.enableCustomBlocks) initOresFromJSON()
        LootTables.reload()

        val lootTableReload = object: SimplePreparableReloadListener<Unit>() {
            override fun prepare(manager: ResourceManager, profiler: ProfilerFiller) {}
            override fun apply(preparations: Unit, manager: ResourceManager, profiler: ProfilerFiller) = LootTables.reload()
        }

        //? if >=1.21.4 || fabricLike
        val lootTableReloadId = ResLoc.parse("$ModId:config_loot_table")

        //? if forgeLike {
        /*biomeModifierSerializers.register("dimore_modifier", Supplier { DimOreModifier.codec })
        NeoForge.EVENT_BUS.addListener { event: AddReloadListenerEvent ->
            //? if >=1.21.4 {
            event.addListener(lootTableReloadId, lootTableReload)
            //?} else {
            /*event.addListener(lootTableReload)
            *///?}
        }
        *///?} else {
        FabricFeatures.init()

        ResourceLoader.get(PackType.SERVER_DATA)
            //? if >=1.21.9 {
            //$ if >1.21.11 '.registerReloadListener(lootTableReloadId, lootTableReload)' else '.registerReloader(lootTableReloadId, lootTableReload)'
            .registerReloadListener(lootTableReloadId, lootTableReload)
            //?} else {
            /*.registerReloadListener(object : IdentifiableResourceReloadListener {
                override fun getFabricId(): ResLoc = lootTableReloadId
                override fun reload(
                    preparationBarrier: PreparableReloadListener.PreparationBarrier, resourceManager: ResourceManager,
                    //? if <=1.21.1
                    profilerFiller: ProfilerFiller, profilerFiller2: ProfilerFiller,
                    executor: Executor, executor2: Executor
                ): CompletableFuture<Void?>? = lootTableReload.reload(preparationBarrier, resourceManager,
                    //? if <=1.21.1
                    profilerFiller, profilerFiller2,
                    executor, executor2)
            })
            *///? }
        //?}
    }

    private fun initOresFromJSON() {
        postBlocks.putAll(ConfigFiles.load<PostBlock>("custom"))
        postBlocks.forEach { (id, config) ->
            val name = config.displayName.takeIf { it.isNotEmpty() }?.let { Component.translatable(it) }
            registerBlock(id, { properties ->
                if (config.isRedstone) NamedRedstoneBlock(properties, name)
                else NamedExperienceBlock(config.experienceDrop.asMC(), properties, name)
            }, config.properties.asBlockBehaviourProperties(config.mining != null), true)
        }
    }

    fun getPostBlocks(): Map<String, PostBlock> = postBlocks.toMap()

    private fun registerOres() {
        OreCatalog.all(DimOreConfigManager.config).forEach { ore ->
            if (ore.oreType == OreTypes.REDSTONE) {
                registerRedstone(ore.id, ore.dimensionType)
            } else {
                registerOre(ore.id, ore.oreType, ore.dimensionType)
            }
        }
    }

    private fun registerOre(id: String, oreType: OreType, oreDimensionType: OreDimensionType) = registerBlock(
        id,
        { p -> DimensionalOreBlock(oreType, oreDimensionType, p) },
        BlockBehaviour.Properties.ofFullCopy(Blocks.STONE),
        true
    )

    private fun registerRedstone(id: String, oreDimensionType: OreDimensionType) = registerBlock(
        id,
        { p -> DimensionalRedstoneOre(oreDimensionType, p) },
        BlockBehaviour.Properties.ofFullCopy(Blocks.STONE),
        true
    )

    //? if neoforge {
    /*private fun <B: Block> registerBlock(
        id: String,
        block: (BlockBehaviour.Properties) -> B,
        properties: BlockBehaviour.Properties,
        shouldRegisterItem: Boolean
    ): DeferredBlock<B> {
        //? if >1.21.1 {
        val blockKey = { it: ResLoc -> ResourceKey.create(Registries.BLOCK, it) }
        val bl = blockRegistry.register(id) { rk ->
            block(properties.setId(blockKey(rk)))
        }
        //?} else
        //val bl = blockRegistry.register(id, Supplier { block(properties) })

        if (shouldRegisterItem) {
            //? if >1.21.1 {
            itemRegistry.register(id) { rk ->
                NamedBlockItem(
                    bl.get(),
                    Item.Properties()
                        .setId(ResourceKey.create(Registries.ITEM, rk))
                        .useBlockDescriptionPrefix()
                )
            }
            //?} else
            //itemRegistry.register(id, Supplier { NamedBlockItem(bl.get(), Item.Properties()) })
        }

        blockHolders[id] = bl

        return bl
    }
    *///?} else {
    private fun registerBlock(id: String, factory: (BlockBehaviour.Properties) -> Block, properties: BlockBehaviour.Properties, shouldRegisterItem: Boolean): Block {
        val blockKey = ResourceKey.create(Registries.BLOCK, ResLoc.fromNamespaceAndPath(ModId, id))
        val b = factory(
            properties
                //$ if >1.21.1 '.setId(blockKey)' else '//.setId(blockKey)'
                .setId(blockKey)
        )

        if (shouldRegisterItem) {
            val props = Item.Properties()
            val itemKey = ResourceKey.create(Registries.ITEM, ResLoc.fromNamespaceAndPath(ModId, id))
            //? if >1.21.1
            props.setId(itemKey).useBlockDescriptionPrefix()
            val blockItem = NamedBlockItem(b, props)
            Registry.register(BuiltInRegistries.ITEM, itemKey, blockItem)
        }

        return Registry.register(BuiltInRegistries.BLOCK, blockKey, b)
    }
    //?}
}
