package com.waypoint.core.json

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

/** Lenient accessors so a missing or mistyped field yields null instead of an exception. */
internal fun parseJson(text: String): JsonElement = Json.parseToJsonElement(text)

internal fun JsonElement?.obj(key: String): JsonObject? = (this as? JsonObject)?.get(key) as? JsonObject
internal fun JsonElement?.arr(key: String): JsonArray? = (this as? JsonObject)?.get(key) as? JsonArray
internal fun JsonElement?.prim(key: String): JsonPrimitive? =
    ((this as? JsonObject)?.get(key) as? JsonPrimitive)?.takeIf { it !is JsonNull }
internal fun JsonElement?.str(key: String): String? = prim(key)?.contentOrNull
internal fun JsonElement?.dbl(key: String): Double? = prim(key)?.doubleOrNull
internal fun JsonElement?.int(key: String): Int? = prim(key)?.intOrNull
internal fun JsonElement?.long(key: String): Long? = prim(key)?.longOrNull
internal fun JsonElement?.asArray(): JsonArray? = this as? JsonArray
