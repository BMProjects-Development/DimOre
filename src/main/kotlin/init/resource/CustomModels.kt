package com.algorithmlx.dimore.init.resource

import com.algorithmlx.dimore.ModId
import com.algorithmlx.dimore.init.Registry
import com.algorithmlx.dimore.util.ResLoc
import net.minecraft.server.packs.resources.IoSupplier
import java.io.InputStream

object CustomModels {
    const val PACK_ID = "dimore_default_models"

    fun create(): Map<ResLoc, IoSupplier<InputStream>> = buildMap {
        fun model(path: String, json: String) {
            put(ResLoc.fromNamespaceAndPath(ModId, "$path.json"), IoSupplier { json.byteInputStream() })
        }

        for (id in Registry.getPostBlocks().keys) {
            val block = "$ModId:block/$id"
            model("blockstates/$id", """{"variants":{"":{"model":"$block"}}}""")
            model("models/block/$id", """{"parent":"minecraft:block/cube_all","textures":{"all":"$block"}}""")
            model("models/item/$id", """{"parent":"$block"}""")
            model("items/$id", """{"model":{"type":"minecraft:model","model":"$block"}}""")
        }
    }
}
