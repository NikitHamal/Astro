@file:Suppress("unused")

package org.json

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

open class JSONException(message: String? = null, cause: Throwable? = null) : Exception(message, cause)

open class JSONObject {
    private val map = LinkedHashMap<String, Any?>()

    constructor()

    constructor(json: String) {
        val parsed = try {
            Json.parseToJsonElement(json)
        } catch (e: Exception) {
            throw JSONException("Invalid JSON object: ${e.message}", e)
        }
        if (parsed !is JsonObject) {
            throw JSONException("Value is not a JSONObject")
        }
        for ((k, v) in parsed) {
            map[k] = fromJsonElement(v)
        }
    }

    constructor(copyFrom: Map<*, *>) {
        for ((k, v) in copyFrom) {
            if (k != null) {
                map[k.toString()] = wrap(v)
            }
        }
    }

    fun put(name: String, value: Any?): JSONObject {
        if (value == null) {
            map.remove(name)
        } else {
            map[name] = value
        }
        return this
    }

    fun put(name: String, value: Boolean): JSONObject = put(name, value as Any)
    fun put(name: String, value: Double): JSONObject = put(name, value as Any)
    fun put(name: String, value: Int): JSONObject = put(name, value as Any)
    fun put(name: String, value: Long): JSONObject = put(name, value as Any)

    fun opt(name: String): Any? = map[name]

    fun get(name: String): Any = map[name] ?: throw JSONException("No value for $name")

    fun has(name: String): Boolean = map.containsKey(name)

    fun keys(): Iterator<String> = map.keys.iterator()

    fun length(): Int = map.size

    fun optString(name: String): String = optString(name, "")

    fun optString(name: String, fallback: String): String {
        val v = map[name] ?: return fallback
        return if (v === NULL) fallback else v.toString()
    }

    fun optInt(name: String): Int = optInt(name, 0)

    fun optInt(name: String, fallback: Int): Int {
        return when (val v = map[name]) {
            is Number -> v.toInt()
            is String -> v.toIntOrNull() ?: fallback
            else -> fallback
        }
    }

    fun optBoolean(name: String): Boolean = optBoolean(name, false)

    fun optBoolean(name: String, fallback: Boolean): Boolean {
        return when (val v = map[name]) {
            is Boolean -> v
            is String -> v.toBooleanStrictOrNull() ?: fallback
            else -> fallback
        }
    }

    fun optJSONObject(name: String): JSONObject? = map[name] as? JSONObject

    fun optJSONArray(name: String): JSONArray? = map[name] as? JSONArray

    internal fun toJsonElement(): JsonObject {
        val out = LinkedHashMap<String, JsonElement>(map.size)
        for ((k, v) in map) {
            out[k] = toElement(v)
        }
        return JsonObject(out)
    }

    override fun toString(): String = toJsonElement().toString()

    fun toString(indentSpaces: Int): String = toString()

    companion object {
        @JvmField
        val NULL: Any = object : Any() {
            override fun equals(other: Any?): Boolean = other == null || other === this
            override fun toString(): String = "null"
        }

        @JvmStatic
        fun quote(data: String?): String = JsonPrimitive(data ?: "").toString()

        internal fun wrap(value: Any?): Any? = when (value) {
            null -> null
            is JSONObject, is JSONArray, is String, is Number, is Boolean -> value
            is Map<*, *> -> JSONObject(value)
            is Collection<*> -> JSONArray(value)
            else -> value.toString()
        }

        internal fun fromJsonElement(el: JsonElement): Any? = when (el) {
            is JsonNull -> null
            is JsonObject -> JSONObject().apply {
                for ((k, v) in el) put(k, fromJsonElement(v))
            }
            is JsonArray -> JSONArray().apply {
                for (item in el) put(fromJsonElement(item))
            }
            is JsonPrimitive -> {
                if (el.isString) {
                    el.content
                } else {
                    el.booleanOrNull ?: el.intOrNull ?: el.longOrNull ?: el.doubleOrNull ?: el.content
                }
            }
        }

        internal fun toElement(value: Any?): JsonElement = when (value) {
            null, NULL -> JsonNull
            is JSONObject -> value.toJsonElement()
            is JSONArray -> value.toJsonElement()
            is Boolean -> JsonPrimitive(value)
            is Number -> JsonPrimitive(value)
            is String -> JsonPrimitive(value)
            else -> JsonPrimitive(value.toString())
        }
    }
}

open class JSONArray {
    private val list = ArrayList<Any?>()

    constructor()

    constructor(copyFrom: Collection<*>) {
        for (item in copyFrom) {
            list.add(JSONObject.wrap(item))
        }
    }

    constructor(json: String) {
        val parsed = try {
            Json.parseToJsonElement(json)
        } catch (e: Exception) {
            throw JSONException("Invalid JSON array: ${e.message}", e)
        }
        if (parsed !is JsonArray) {
            throw JSONException("Value is not a JSONArray")
        }
        for (item in parsed) {
            list.add(JSONObject.fromJsonElement(item))
        }
    }

    fun put(value: Any?): JSONArray {
        list.add(value)
        return this
    }

    fun length(): Int = list.size

    fun opt(index: Int): Any? = list.getOrNull(index)

    fun optJSONObject(index: Int): JSONObject? = list.getOrNull(index) as? JSONObject

    fun optString(index: Int, fallback: String = ""): String {
        val v = list.getOrNull(index) ?: return fallback
        return if (v === JSONObject.NULL) fallback else v.toString()
    }

    internal fun toJsonElement(): JsonArray = JsonArray(list.map { JSONObject.toElement(it) })

    override fun toString(): String = toJsonElement().toString()
}
