// NEXUSWAVE-WATCH-ANDROID - messages and stored values that arrive cut, changed or with other kinds of values.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package nexuswave.watch

import javax.crypto.KeyGenerator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class DamagedInputTest {
    private val pin = "ab".repeat(32)
    private val message = """{"v":1,"address":"https://radio.lan:18543","fingerprint":"$pin","token":"sample-value","issued":10}"""

    @Test
    fun aHandoffCutAtAnyLengthIsRefused() {
        assertNotNull(parseHandoff(message.toByteArray()))
        for (length in 0 until message.length) assertNull(parseHandoff(message.substring(0, length).toByteArray()), "$length")
        assertNull(parseHandoff(ByteArray(4_096) { '{'.code.toByte() }))
    }

    @Test
    fun aSealedTokenChangedInAnyByteDoesNotOpen() {
        val sealer = Sealer(KeyGenerator.getInstance("AES").apply { init(256) }.generateKey())
        val sealed = sealer.seal("sample-value", "host|pin")
        assertEquals("sample-value", sealer.open(sealed, "host|pin"))
        for (at in sealed.indices) {
            for (bit in listOf(1, 128)) {
                val changed = sealed.copyOf().also { it[at] = (it[at].toInt() xor bit).toByte() }
                assertNull(sealer.open(changed, "host|pin"), "byte $at bit $bit")
            }
        }
        for (length in 0 until sealed.size) assertNull(sealer.open(sealed.copyOf(length), "host|pin"), "$length")
    }

    @Test
    fun answersCutAtAnyLengthAreReadWithoutFailing() {
        val nodes = """{"nodes":[{"node_id":"mpx-1","online":false}]}"""
        val chain = """{"simulated":true,"nodes":[{"node_id":"mpx-1","level_dbfs":-12,"rds":{"pi":"E123","ps":"NAME"}}]}"""
        val alarms = """{"active":[{"node_id":"tx-1","code":"level_silence","severity":"critical","acknowledged":false}]}"""
        val chains = """{"chains":[{"chain_id":"fm","active":"main","locks":[1],"legs":[null,{"leg":"main"}]}]}"""
        for (body in listOf(nodes, chain, alarms, chains)) {
            for (length in 0..body.length) {
                val cut = body.substring(0, length)
                summaryOf(cut, chain)
                summaryOf(nodes, cut)
                alarmsOf(cut)
                chainsOf(cut)
            }
        }
    }
}
