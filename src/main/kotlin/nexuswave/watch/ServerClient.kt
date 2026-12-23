// NEXUSWAVE-WATCH-ANDROID - signing in and reading from the server.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package nexuswave.watch

import org.json.JSONException
import org.json.JSONObject

/** The level of the audio of one node. */
data class Level(val node: String, val dbfs: Double)

/** What the watch shows: nothing of it can change anything on the server. A node that is offline is an alert. */
data class Summary(val online: Int, val total: Int, val levels: List<Level>, val simulated: Boolean, val alerts: List<Alert>)

/** Signs in and reads. The only requests that are not reads are signing in and out. */
class ServerClient(private val transport: Transport) {
    /**
     * With a [user], signs in with the password and, when the account asks for it, the one-time [code], and answers the
     * token of the session. Without a user, [secret] is the read token of the server, which is checked and answered.
     */
    fun signIn(user: String, secret: String, code: String): Outcome<String> = attempt {
        if (user.isBlank()) {
            if (!isToken(secret)) return@attempt Outcome.Failed(Problem.CREDENTIALS)
            val answer = transport.send("GET", "/api/v1/info", secret, null)
            if (answer.status == 200 && json(answer.body)?.has("version") == true) return@attempt Outcome.Ok(secret)
            return@attempt Outcome.Failed(if (answer.status == 401) Problem.CREDENTIALS else problemOf(answer.status))
        }
        val body = JSONObject().put("name", user.trim()).put("password", secret)
        if (code.isNotBlank()) body.put("code", code.trim())
        val answer = transport.send("POST", "/api/v1/login", null, body.toString())
        if (answer.status == 200) {
            val token = json(answer.body)?.optString("token").orEmpty()
            return@attempt if (isToken(token)) Outcome.Ok(token) else Outcome.Failed(Problem.NOT_THIS_SERVER)
        }
        if (answer.status != 401) return@attempt Outcome.Failed(problemOf(answer.status))
        // The server does not say whether it was the password or the code that was wrong.
        val needsCode = json(answer.body)?.optString("error") == "code_required"
        Outcome.Failed(if (needsCode) Problem.CODE_REQUIRED else Problem.CREDENTIALS)
    }

    fun read(token: String): Outcome<Summary> = attempt {
        val nodes = transport.send("GET", "/api/v1/nodes", token, null)
        if (nodes.status != 200) return@attempt Outcome.Failed(problemOf(nodes.status))
        val chain = transport.send("GET", "/api/v1/chain", token, null)
        if (chain.status != 200) return@attempt Outcome.Failed(problemOf(chain.status))
        summaryOf(nodes.body, chain.body)?.let { Outcome.Ok(it) } ?: Outcome.Failed(Problem.NOT_THIS_SERVER)
    }

    /** Ends the session on the server. A read token has no session, and a failure changes nothing here. */
    fun signOut(token: String) {
        attempt { Outcome.Ok(transport.send("POST", "/api/v1/logout", token, "{}")) }
    }

    private fun problemOf(status: Int): Problem = when (status) {
        401 -> Problem.SIGNED_OUT
        403 -> Problem.FORBIDDEN
        429 -> Problem.TOO_MANY
        else -> Problem.NOT_THIS_SERVER
    }
}

private fun json(body: String): JSONObject? = try {
    JSONObject(body)
} catch (_: JSONException) {
    null
}

/** The summary of the answers of `/api/v1/nodes` and `/api/v1/chain`; null when they are not such answers. */
fun summaryOf(nodesBody: String, chainBody: String): Summary? {
    val nodes = json(nodesBody)?.optJSONArray("nodes") ?: return null
    val chain = json(chainBody) ?: return null
    val measured = chain.optJSONArray("nodes") ?: return null
    val all = (0 until nodes.length()).mapNotNull { nodes.optJSONObject(it) }
    val inbox = AlertInbox()
    all.filterNot { it.optBoolean("online") }.forEach {
        val id = it.optString("node_id")
        inbox.receive(Alert(id, id, critical = true))
    }
    val levels = (0 until measured.length()).mapNotNull { measured.optJSONObject(it) }
        .filter { !it.optDouble("level_dbfs").isNaN() }
        .map { Level(it.optString("node_id"), it.optDouble("level_dbfs")) }
    return Summary(all.count { it.optBoolean("online") }, all.size, levels, chain.optBoolean("simulated"), inbox.list())
}
