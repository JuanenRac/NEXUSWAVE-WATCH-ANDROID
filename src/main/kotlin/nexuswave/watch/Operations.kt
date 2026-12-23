// NEXUSWAVE-WATCH-ANDROID - alarms and main and backup chains as the server answers them.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package nexuswave.watch

import org.json.JSONException
import org.json.JSONObject

private val ID = Regex("^[a-z0-9][a-z0-9-]{0,62}$")
private val CODE = Regex("^[a-z0-9_]{1,64}$")
private const val ALARMS_SHOWN = 20

/** The roles that may acknowledge an alarm; the server decides again. */
private val ACKNOWLEDGING = setOf("admin", "technician", "operator")

fun mayAcknowledge(role: String?): Boolean = role in ACKNOWLEDGING

/** [severity] is `info`, `warning` or `critical`. */
data class Alarm(val node: String, val code: String, val severity: String, val acknowledged: Boolean)

/** The selected leg of a chain (`main` or `backup`). The watch only shows it. */
data class ChainState(val id: String, val active: String, val manual: Boolean, val locked: Boolean, val legs: List<Pair<String, String>>)

private fun parse(body: String): JSONObject? = try {
    JSONObject(body)
} catch (_: JSONException) {
    null
}

private fun objects(data: JSONObject?, name: String): List<JSONObject>? {
    val array = data?.optJSONArray(name) ?: return null
    return (0 until array.length()).mapNotNull { array.optJSONObject(it) }
}

/** The active alarms as the server sorts them, worst first; null when the answer is not one of the alarms. */
fun alarmsOf(body: String): List<Alarm>? = objects(parse(body), "active")?.mapNotNull {
    val node = it.optString("node_id")
    val code = it.optString("code")
    val severity = it.optString("severity")
    if (!ID.matches(node) || !CODE.matches(code) || severity !in setOf("info", "warning", "critical")) return@mapNotNull null
    Alarm(node, code, severity, it.optBoolean("acknowledged"))
}?.take(ALARMS_SHOWN)

fun chainsOf(body: String): List<ChainState>? = objects(parse(body), "chains")?.mapNotNull { chain ->
    val id = chain.optString("chain_id")
    val active = chain.optString("active")
    if (!ID.matches(id) || active !in setOf("main", "backup")) return@mapNotNull null
    val legs = objects(chain, "legs").orEmpty().map { it.optString("leg") to it.optString("health") }
    ChainState(id, active, chain.optString("mode") == "manual", (chain.optJSONArray("locks")?.length() ?: 0) > 0, legs)
}

/** Title of an alarm code. alarm_codes.json is a copy of the one of NEXUSWAVE-CORE: change it there. */
object AlarmCatalogue {
    private val catalogue: JSONObject by lazy {
        val stream = requireNotNull(AlarmCatalogue::class.java.getResourceAsStream("/alarm_codes.json"))
        JSONObject(stream.use { it.readBytes().toString(Charsets.UTF_8) })
    }

    val codes: List<String> get() = catalogue.keys().asSequence().toList()

    fun title(code: String, language: String): String {
        val texts = catalogue.optJSONObject(code)?.optJSONObject("text")
        return (texts?.optJSONObject(language) ?: texts?.optJSONObject("en"))?.optString("title") ?: code
    }
}
