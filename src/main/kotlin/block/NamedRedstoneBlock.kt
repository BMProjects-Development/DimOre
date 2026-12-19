package com.algorithmlx.dimore.block

//? if >=26.4.0
//import com.algorithmlx.dimore.util.OreTypes
import net.minecraft.network.chat.MutableComponent
import net.minecraft.world.level.block.RedStoneOreBlock

class NamedRedstoneBlock(
    properties: Properties,
    val component: MutableComponent? = null
): RedStoneOreBlock(
    //? if >=26.4.0
    //OreTypes.REDSTONE.experienceDrop,
    properties
) {
    override fun getName(): MutableComponent = component ?: super.getName()
}