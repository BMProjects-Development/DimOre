package com.algorithmlx.dimore.init

import com.algorithmlx.dimore.ModId
import com.algorithmlx.dimore.init.config.DimOreConfigManager
import com.algorithmlx.dimore.init.post.loot.ItemEntry
import com.algorithmlx.dimore.init.post.loot.SimpleLootTable
import com.algorithmlx.dimore.util.ResLoc
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.ResourceKey
//$ if >=1.21.6 'import net.minecraft.core.HolderLookup' else 'import net.minecraft.core.HolderGetter'
import net.minecraft.core.HolderLookup
import net.minecraft.world.level.storage.loot.LootTable
import net.minecraft.world.level.storage.loot.LootPool
import net.minecraft.world.level.storage.loot.entries.AlternativesEntry
import net.minecraft.world.level.storage.loot.entries.LootItem
//$ if >=26.3.0 'import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders' else 'import net.minecraft.world.level.storage.loot.providers.number.ConstantValue'
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue
//? if >=26.3.0 {
/*import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders
*///?}

object LootTables {
    @Volatile
    private var simpleLootTables = emptyMap<String, SimpleLootTable>()

    fun reload() {
        if (!DimOreConfigManager.config.enableLootTables) return
        simpleLootTables = ConfigFiles.load<SimpleLootTable>("loot").map { (id, table) ->
            table.target.ifEmpty { "$ModId:blocks/$id" } to table
        }.toMap()
    }

    @JvmStatic
    //$ if >=1.21.6 'fun getLoot(requestedId: ResourceKey<LootTable>, lookup: HolderLookup.Provider): LootTable? {' else 'fun getLoot(requestedId: ResourceKey<LootTable>, lookup: HolderGetter.Provider): LootTable? {'
    fun getLoot(requestedId: ResourceKey<LootTable>, lookup: HolderLookup.Provider): LootTable? {
        val resourceId =
            //$ if >1.21.10 'requestedId.identifier()' else 'requestedId.location()'
            requestedId.identifier()

        val table = simpleLootTables[resourceId.toString()] ?: return null

        val entries = table.entries.sortedBy { it.requires.isEmpty() }.map { entry ->
            val itemId = if (entry is ItemEntry) entry.id else
                "${resourceId.namespace}:${resourceId.path.substringAfterLast('/')}"
            val item = BuiltInRegistries.ITEM
                //$ if >1.21.1 '.getValue(ResLoc.parse(itemId))' else '.get(ResLoc.parse(itemId))'
                .getValue(ResLoc.parse(itemId))
            var lootItem = LootItem.lootTableItem(item)

            entry.requires.forEach { condition -> lootItem = lootItem.`when`(condition.asMC(lookup)) }
            entry.functions.forEach { function -> lootItem = lootItem.apply(function.asMC(lookup)) }
            lootItem
        }

        return LootTable.lootTable().withPool(LootPool.lootPool()
            //$ if >=26.3.0 '.setRolls(ContextIntProviders.fromFloat(ContextFloatProviders.exactly(table.rolls)))' else '.setRolls(ConstantValue.exactly(table.rolls))'
            .setRolls(ConstantValue.exactly(table.rolls))
            //$ if >=26.3.0 '.setBonusRolls(ContextFloatProviders.exactly(table.bonusRolls))' else '.setBonusRolls(ConstantValue.exactly(table.bonusRolls))'
            .setBonusRolls(ConstantValue.exactly(table.bonusRolls))
            .add(AlternativesEntry.alternatives(*entries.toTypedArray()))).build()
    }
}
