package com.algorithmlx.dimore.init.resource

object ClientResourcePaths {
    fun fileName(path: String): String? = when {
        path.startsWith("blockstates/custom.") && path.endsWith(".json") ->
            "blockstate." + path.removePrefix("blockstates/custom.")

        path.startsWith("models/block/custom.") && path.endsWith(".json") ->
            "block.model." + path.removePrefix("models/block/custom.")

        path.startsWith("items/custom.") && path.endsWith(".json") ->
            "items." + path.removePrefix("items/custom.")

        path.startsWith("models/item/custom.") && path.endsWith(".json") ->
            "item.model." + path.removePrefix("models/item/custom.")

        path.startsWith("textures/") && path.endsWith(".png") ->
            "texture." + path.removePrefix("textures/").replace('/', '.')

        path.endsWith(".png") && !path.contains("/") -> "texture.$path"
        else -> null
    }

    fun resourcePath(fileName: String): String? = when {
        fileName.startsWith("blockstate.") && fileName.endsWith(".json") ->
            "blockstates/custom." + fileName.removePrefix("blockstate.")

        fileName.startsWith("block.model.") && fileName.endsWith(".json") ->
            "models/block/custom." + fileName.removePrefix("block.model.")

        fileName.startsWith("items.") && fileName.endsWith(".json") ->
            "items/custom." + fileName.removePrefix("items.")

        fileName.startsWith("item.model.") && fileName.endsWith(".json") ->
            "models/item/custom." + fileName.removePrefix("item.model.")

        fileName.startsWith("texture.") && fileName.endsWith(".png") -> {
            val path = fileName.removePrefix("texture.").removeSuffix(".png")
            "textures/${path.replace('.', '/')}.png"
        }

        else -> null
    }
}
