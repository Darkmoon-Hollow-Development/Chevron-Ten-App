package xyz.chevronten.app.json

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray as KJsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject as KJsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

/**
 * A small stand-in for Android's org.json, so the same parsing code runs on Android and iPhone.
 * Only the methods the app uses are here; they behave like org.json's.
 */
class JSONException(message: String) : Exception(message)

private val parser = Json { isLenient = true }

private fun wrap(e: JsonElement?): Any? = when (e) {
    null, JsonNull -> null
    is KJsonObject -> JSONObject(e)
    is KJsonArray -> JSONArray(e)
    is JsonPrimitive -> if (e.isString) e.content else e.booleanOrNull ?: e.longOrNull ?: e.doubleOrNull ?: e.content
}

private fun unwrap(v: Any?): JsonElement = when (v) {
    null -> JsonNull
    is JsonElement -> v
    is JSONObject -> v.toElement()
    is JSONArray -> v.toElement()
    is String -> JsonPrimitive(v)
    is Number -> JsonPrimitive(v)
    is Boolean -> JsonPrimitive(v)
    is Collection<*> -> KJsonArray(v.map { unwrap(it) })
    else -> JsonPrimitive(v.toString())
}

private fun JsonElement?.asLong(): Long? = (this as? JsonPrimitive)?.let { p -> p.longOrNull ?: p.doubleOrNull?.toLong() ?: p.contentOrNull?.toLongOrNull() }
private fun JsonElement?.asBool(): Boolean? = (this as? JsonPrimitive)?.let { p -> p.booleanOrNull ?: p.longOrNull?.let { it != 0L } ?: p.contentOrNull?.let { it == "true" || it == "1" } }

class JSONObject private constructor(private val map: LinkedHashMap<String, JsonElement>) {
    constructor() : this(LinkedHashMap())
    internal constructor(o: KJsonObject) : this(LinkedHashMap(o))
    constructor(text: String) : this(
        (try { parser.parseToJsonElement(text) } catch (e: Exception) { throw JSONException("Not JSON") }) as? KJsonObject
            ?: throw JSONException("Not a JSON object")
    )

    internal fun toElement() = KJsonObject(map)

    fun has(key: String) = map.containsKey(key)
    fun isNull(key: String) = map[key].let { it == null || it is JsonNull }
    fun length() = map.size
    fun keys(): Iterator<String> = map.keys.iterator()

    fun put(key: String, value: Any?): JSONObject { map[key] = unwrap(value); return this }

    fun opt(key: String): Any? = wrap(map[key])
    fun optString(key: String, fallback: String = ""): String = when (val e = map[key]) {
        null, JsonNull -> fallback
        is JsonPrimitive -> e.content
        else -> e.toString()
    }
    fun optInt(key: String, fallback: Int = 0): Int = map[key].asLong()?.toInt() ?: fallback
    fun optLong(key: String, fallback: Long = 0L): Long = map[key].asLong() ?: fallback
    fun optBoolean(key: String, fallback: Boolean = false): Boolean = map[key].asBool() ?: fallback
    fun optDouble(key: String, fallback: Double = Double.NaN): Double = (map[key] as? JsonPrimitive)?.let { it.doubleOrNull ?: it.contentOrNull?.toDoubleOrNull() } ?: fallback
    fun optJSONObject(key: String): JSONObject? = (map[key] as? KJsonObject)?.let { JSONObject(it) }
    fun optJSONArray(key: String): JSONArray? = (map[key] as? KJsonArray)?.let { JSONArray(it) }

    private fun need(key: String): JsonElement = map[key]?.takeIf { it !is JsonNull } ?: throw JSONException("JSONObject[\"$key\"] not found.")
    fun getString(key: String): String = (need(key) as? JsonPrimitive)?.content ?: throw JSONException("JSONObject[\"$key\"] is not a string.")
    fun getInt(key: String): Int = need(key).asLong()?.toInt() ?: throw JSONException("JSONObject[\"$key\"] is not a number.")
    fun getLong(key: String): Long = need(key).asLong() ?: throw JSONException("JSONObject[\"$key\"] is not a number.")
    fun getBoolean(key: String): Boolean = need(key).asBool() ?: throw JSONException("JSONObject[\"$key\"] is not a boolean.")
    fun getJSONObject(key: String): JSONObject = (need(key) as? KJsonObject)?.let { JSONObject(it) } ?: throw JSONException("JSONObject[\"$key\"] is not an object.")
    fun getJSONArray(key: String): JSONArray = (need(key) as? KJsonArray)?.let { JSONArray(it) } ?: throw JSONException("JSONObject[\"$key\"] is not an array.")

    override fun toString(): String = toElement().toString()
}

class JSONArray private constructor(private val list: MutableList<JsonElement>) {
    constructor() : this(mutableListOf())
    internal constructor(a: KJsonArray) : this(a.toMutableList())
    constructor(items: Collection<*>) : this(items.map { unwrap(it) }.toMutableList())
    constructor(text: String) : this(
        ((try { parser.parseToJsonElement(text) } catch (e: Exception) { throw JSONException("Not JSON") }) as? KJsonArray
            ?: throw JSONException("Not a JSON array")).toMutableList()
    )

    internal fun toElement() = KJsonArray(list)

    fun length() = list.size
    fun put(value: Any?): JSONArray { list.add(unwrap(value)); return this }
    fun opt(i: Int): Any? = wrap(list.getOrNull(i))
    fun optInt(i: Int, fallback: Int = 0): Int = list.getOrNull(i).asLong()?.toInt() ?: fallback
    fun optString(i: Int, fallback: String = ""): String = (list.getOrNull(i) as? JsonPrimitive)?.content ?: fallback
    fun optJSONObject(i: Int): JSONObject? = (list.getOrNull(i) as? KJsonObject)?.let { JSONObject(it) }
    fun getJSONObject(i: Int): JSONObject = optJSONObject(i) ?: throw JSONException("JSONArray[$i] is not an object.")
    fun getString(i: Int): String = (list.getOrNull(i) as? JsonPrimitive)?.content ?: throw JSONException("JSONArray[$i] not found.")
    fun getInt(i: Int): Int = list.getOrNull(i).asLong()?.toInt() ?: throw JSONException("JSONArray[$i] is not a number.")

    override fun toString(): String = toElement().toString()
}
