// NEXUSWAVE-WATCH-ANDROID - tests of the client.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package nexuswave.watch

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val NODES = """{"nodes":[{"node_id":"a","online":true},{"node_id":"b","online":false}]}"""
private const val CHAIN = """{"simulated":true,"nodes":[{"node_id":"a","level_dbfs":-18.5},{"node_id":"x"}]}"""

class ServerClientTest {
    private val sent = mutableListOf<String>()

    private fun client(answer: (String) -> Response) = ServerClient { method, route, bearer, body ->
        sent.add("$method $route $bearer ${body.orEmpty()}")
        answer(route)
    }

    @Test
    fun aUserSignsInAndGetsTheTokenOfTheSession() {
        val client = client { Response(200, """{"token":"abc","name":"ana","role":"observer"}""") }
        assertEquals(Outcome.Ok("abc"), client.signIn("ana", "long password", ""))
        assertTrue(sent.single().startsWith("POST /api/v1/login null "))
        assertTrue("\"name\":\"ana\"" in sent.single())
        assertTrue("code" !in sent.single())
    }

    @Test
    fun theSecondFactorIsAskedForAndSent() {
        assertEquals(Outcome.Failed(Problem.CODE_REQUIRED), client { Response(401, """{"error":"code_required"}""") }.signIn("ana", "p", ""))
        assertEquals(Outcome.Failed(Problem.CREDENTIALS), client { Response(401, """{"error":"unauthorized"}""") }.signIn("ana", "p", "000000"))
        assertTrue("\"code\":\"000000\"" in sent.last())
        assertEquals(Outcome.Failed(Problem.TOO_MANY), client { Response(429, "") }.signIn("ana", "p", ""))
    }

    @Test
    fun aReadTokenIsCheckedWithoutSigningIn() {
        val good = client { Response(200, """{"name":"nexuswave-server","version":"0.0.2"}""") }
        assertEquals(Outcome.Ok("tok"), good.signIn("", "tok", ""))
        assertEquals("GET /api/v1/info tok ", sent.single())
        assertEquals(Outcome.Failed(Problem.CREDENTIALS), client { Response(401, "") }.signIn("", "tok", ""))
        assertEquals(Outcome.Failed(Problem.CREDENTIALS), good.signIn("", "two words", ""))
    }

    @Test
    fun readingOnlyReadsAndAnOfflineNodeIsAnAlert() {
        val client = client { Response(200, if (it.endsWith("nodes")) NODES else CHAIN) }
        val summary = (client.read("tok") as Outcome.Ok).value
        assertEquals(1, summary.online)
        assertEquals(2, summary.total)
        assertEquals(listOf(Level("a", -18.5)), summary.levels)
        assertTrue(summary.simulated)
        assertEquals(listOf("b"), summary.alerts.map { it.id })
        assertEquals(listOf("nodes", "chain", "alarms", "redundancy").map { "GET /api/v1/$it tok " }, sent)
    }

    @Test
    fun anEndedSessionAndAStrangeAnswerAreToldApart() {
        assertEquals(Outcome.Failed(Problem.SIGNED_OUT), client { Response(401, "") }.read("tok"))
        assertEquals(Outcome.Failed(Problem.FORBIDDEN), client { Response(403, "") }.read("tok"))
        assertEquals(Outcome.Failed(Problem.NOT_THIS_SERVER), client { Response(200, "<html>") }.read("tok"))
        assertNull(summaryOf("{}", CHAIN))
    }
}
