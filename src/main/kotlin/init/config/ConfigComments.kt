package com.algorithmlx.dimore.init.config

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.json.*

@OptIn(ExperimentalSerializationApi::class)
object ConfigComments {
    fun injectComments(
        jsonString: String,
        rootDescriptor: SerialDescriptor,
        currentRoot: JsonElement,
        defaultsRoot: JsonElement
    ): String {
        val commentMap = buildCommentMap(rootDescriptor)
        val defaultMap = buildDefaultMap(rootDescriptor, currentRoot, defaultsRoot)
        val lines = jsonString.lines()
        val pathStack = arrayListOf<String>()
        val keyRegex = Regex("""^(\s*)"((?:\\.|[^"\\])*)"\s*:""")
        val indentUnitLength = ConfigManager.json.configuration.prettyPrintIndent.length.coerceAtLeast(1)

        return buildString {
            commentMap[""]?.takeIf(String::isNotBlank)?.let {
                append(it)
                append('\n')
            }

            lines.forEach { line ->
                val match = keyRegex.find(line)

                var currentPath: String? = null
                var openedObjectKey: String? = null

                if (match != null) {
                    val indent = match.groupValues[1]
                    val encodedKey = match.groupValues[2]
                    val key = Json.decodeFromString<String>("\"$encodedKey\"")
                    val indentLevel = indent.length / indentUnitLength

                    while (pathStack.size >= indentLevel) {
                        pathStack.removeAt(pathStack.lastIndex)
                    }

                    currentPath = if (pathStack.isEmpty()) key else "${pathStack.joinToString(".")}.$key"

                    commentMap[currentPath]?.takeIf(String::isNotBlank)?.lineSequence()?.forEach { commentLine ->
                        append(indent)
                        append(commentLine)
                        append('\n')
                    }

                    val valuePart = line.substring(match.range.last + 1).trim().removeSuffix(",").trim()

                    if (valuePart == "{") openedObjectKey = key
                }

                append(line)

                currentPath?.let(defaultMap::get)?.let { defaultValue ->
                    append(" // default: ")
                    append(formatDefaultValue(defaultValue))
                }

                append('\n')

                if (openedObjectKey != null) pathStack += openedObjectKey
            }
        }.trimEnd()
    }

    private fun buildCommentMap(rootDescriptor: SerialDescriptor): Map<String, String> {
        val comments = linkedMapOf<String, MutableList<JsonComment>>()

        fun addAnnotations(path: String, annotations: List<Annotation>) {
            annotations.filterIsInstance<JsonComment>().forEach { annotation ->
                comments.getOrPut(path, ::mutableListOf).add(annotation)
            }
        }

        fun visit(descriptor: SerialDescriptor, prefix: String, recursionStack: MutableSet<String>) {
            addAnnotations(prefix, descriptor.annotations)

            if (!recursionStack.add(descriptor.serialName)) return

            for (index in 0 until descriptor.elementsCount) {
                val elementName = descriptor.getElementName(index)
                val path = if (prefix.isEmpty()) elementName else "$prefix.$elementName"

                addAnnotations(path, descriptor.getElementAnnotations(index))

                val childDescriptor = descriptor.getElementDescriptor(index)

                when (childDescriptor.kind) {
                    StructureKind.CLASS,
                    StructureKind.OBJECT -> visit(childDescriptor, path, recursionStack)
                    else -> Unit
                }
            }

            recursionStack.remove(descriptor.serialName)
        }

        visit(rootDescriptor, "", mutableSetOf())

        return comments.mapValues { (_, annotations) ->
            annotations.distinct().joinToString("\n", transform = ::formatComment)
        }
    }

    private fun buildDefaultMap(
        rootDescriptor: SerialDescriptor,
        currentRoot: JsonElement,
        defaultsRoot: JsonElement
    ): Map<String, JsonElement> {
        val result = linkedMapOf<String, JsonElement>()
        val recursionStack = mutableSetOf<String>()

        fun visit(
            descriptor: SerialDescriptor,
            currentElement: JsonElement,
            defaultElement: JsonElement,
            prefix: String,
            inheritedPolicy: JsonDefaults?
        ) {
            val currentObject = currentElement as? JsonObject ?: return
            val defaultObject = defaultElement as? JsonObject ?: return
            val ownPolicy = descriptor.annotations.filterIsInstance<JsonDefaults>().firstOrNull()
            val policy = ownPolicy ?: inheritedPolicy

            if (!recursionStack.add(descriptor.serialName)) return

            try {
                for (index in 0 until descriptor.elementsCount) {
                    val key = descriptor.getElementName(index)
                    val path = if (prefix.isEmpty()) key else "$prefix.$key"
                    val currentValue = currentObject[key]
                    val defaultValue = defaultObject[key]

                    if (policy != null && descriptor.isElementOptional(index) && defaultObject.containsKey(key)) {
                        val shouldAdd = !policy.onlyIfChanged || currentValue != defaultValue

                        if (shouldAdd && defaultValue is JsonPrimitive) result[path] = defaultValue
                    }

                    if (currentValue != null && defaultValue != null) {
                        val childDescriptor = descriptor.getElementDescriptor(index)
                        val inheritedChildPolicy = policy?.takeIf { it.recursive }

                        visit(childDescriptor, currentValue, defaultValue, path, inheritedChildPolicy)
                    }
                }
            } finally {
                recursionStack.remove(descriptor.serialName)
            }
        }

        visit(rootDescriptor, currentRoot, defaultsRoot, "", null)

        return result
    }

    private fun formatDefaultValue(value: JsonElement): String = value.toString()

    private fun formatComment(annotation: JsonComment): String {
        val lines = annotation.comments.flatMap(String::lines)

        return if (annotation.multiline) buildString {
            append("/*").append('\n')

            lines.forEach { append(" * ").append(it).append('\n') }

            append(" */")
        } else lines.joinToString("\n") { "// $it" }
    }
}
