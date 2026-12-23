// NEXUSWAVE-WATCH-ANDROID - tests of the alarms, the chains, the acknowledging and the themes.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package nexuswave.watch

import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val ALARMS = """{"active":[{"node_id":"tx-1","code":"level_silence","severity":"critical","acknowledged":false},{"node_id":"../x","code":"a","severity":"info"}],"history":[]}"""
private const val CHAINS = """{"simulated":true,"chains":[{"chain_id":"program-sim","active":"backup","mode":"automatic","locks":["flapping"],"legs":[{"leg":"main","health":"failed"}]},{"chain_id":"a/b","active":"main"}]}"""

class OperationsTest {
    private val sent = mutableListOf<String>()

    private fun client(answer: (String) -> Response) = ServerClient { method, route, bearer, body ->
        sent.add("$method $route $bearer ${body.orEmpty()}")
        answer(route)
    }

    @Test
    fun alarmsAndChainsAreReadAndWhatDoesNotFollowTheContractIsLeftOut() {
        assertEquals(listOf(Alarm("tx-1", "level_silence", "critical", false)), alarmsOf(ALARMS))
        assertEquals(listOf(ChainState("program-sim", "backup", false, true, listOf("main" to "failed"))), chainsOf(CHAINS))
        assertNull(alarmsOf("{}"))
        assertNull(chainsOf("<html>"))
    }

    @Test
    fun aServerWithoutTheNewerRoutesStillShowsItsNodes() {
        val client = client {
            when {
                it.endsWith("nodes") -> Response(200, """{"nodes":[]}""")
                it.endsWith("chain") -> Response(200, """{"simulated":false,"nodes":[]}""")
                else -> Response(404, "")
            }
        }
        val summary = (client.read("tok") as Outcome.Ok).value
        assertNull(summary.alarms)
        assertNull(summary.chains)
    }

    @Test
    fun theSummaryCarriesAlarmsChainsAndRds() {
        val client = client {
            Response(
                200,
                when {
                    it.endsWith("nodes") -> """{"nodes":[]}"""
                    it.endsWith("chain") -> """{"simulated":true,"nodes":[{"node_id":"a","level_dbfs":-10,"rds":{"pi":"E201","ps":"RADIO"}}]}"""
                    it.endsWith("alarms") -> ALARMS
                    else -> CHAINS
                },
            )
        }
        val summary = (client.read("tok") as Outcome.Ok).value
        assertEquals(Level("a", -10.0, "E201", "RADIO"), summary.levels.single())
        assertEquals(1, summary.alarms?.size)
        assertEquals("backup", summary.chains?.single()?.active)
    }

    @Test
    fun acknowledgingIsTheOnlyOrderAndSaysWhichAlarm() {
        val client = client { Response(200, "{}") }
        assertEquals(Outcome.Ok(Unit), client.acknowledge("tok", Alarm("tx-1", "level_silence", "critical", false)))
        assertTrue(sent.single().startsWith("POST /api/v1/alarms/acknowledge tok "))
        assertTrue("\"node_id\":\"tx-1\"" in sent.single() && "\"code\":\"level_silence\"" in sent.single())
        assertEquals(Outcome.Failed(Problem.FORBIDDEN), client { Response(403, "") }.acknowledge("tok", Alarm("a", "b", "info", false)))
        assertEquals(Outcome.Failed(Problem.ALARM_GONE), client { Response(404, "") }.acknowledge("tok", Alarm("a", "b", "info", false)))
    }

    @Test
    fun onlyOperatorsAndAboveMayAcknowledge() {
        assertEquals("operator", client { Response(200, """{"name":"ana","role":"operator"}""") }.role("tok"))
        assertNull(client { Response(401, "") }.role("tok"))
        assertTrue(listOf("admin", "technician", "operator").all(::mayAcknowledge))
        assertFalse(mayAcknowledge("observer"))
        assertFalse(mayAcknowledge(null))
    }

    @Test
    fun everyAlarmOfTheCatalogueHasATitleInTheEightLanguages() {
        assertTrue(AlarmCatalogue.codes.isNotEmpty())
        for (code in AlarmCatalogue.codes) {
            for (language in listOf("en", "es", "de", "fr", "it", "ja", "zh", "pt")) {
                val title = AlarmCatalogue.title(code, language)
                assertTrue(title.isNotEmpty() && title != code, "$code $language")
            }
        }
        assertEquals("not_known", AlarmCatalogue.title("not_known", "es"))
    }

    private fun luminance(color: Long): Double {
        fun channel(shift: Int): Double {
            val value = ((color shr shift) and 0xFF) / 255.0
            return if (value <= 0.04045) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    private fun contrast(a: Long, b: Long): Double {
        val x = luminance(a)
        val y = luminance(b)
        return (maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05)
    }

    @Test
    fun everyThemeCanBeReadAndTheChoiceGoesRound() {
        for (theme in WatchThemes.all) {
            for (color in listOf(theme.text, theme.muted, theme.accent, theme.warn, theme.error)) {
                assertTrue(contrast(color, theme.bg) >= 4.5, theme.id)
            }
            assertTrue(contrast(theme.onAccent, theme.accent) >= 4.5, theme.id)
        }
        assertEquals("nexuswave", WatchThemes.resolve("gone").id)
        assertEquals("silver", WatchThemes.next(null).id)
        assertEquals("nexuswave", WatchThemes.next(WatchThemes.all.last().id).id)
    }
}
