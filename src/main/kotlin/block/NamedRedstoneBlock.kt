package com.algorithmlx.dimore.block

import net.minecraft.network.chat.MutableComponent
import net.minecraft.world.level.block.RedStoneOreBlock

class NamedRedstoneBlock(
    properties: Properties,
    val component: MutableComponent? = null
): RedStoneOreBlock(
    //? if >=26.4.0
    //com.algorithmlx.dimore.util.OreTypes.REDSTONE.experienceDrop,
    properties
) {
    override fun getName(): MutableComponent = component ?: super.getName()
}