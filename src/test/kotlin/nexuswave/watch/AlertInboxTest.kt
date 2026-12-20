// NEXUSWAVE-WATCH-ANDROID - tests of the inbox.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package nexuswave.watch

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AlertInboxTest {
    @Test
    fun criticalFirstAndNoRepeats() {
        val inbox = AlertInbox(limit = 2)
        inbox.receive(Alert("a", "first", critical = false))
        inbox.receive(Alert("b", "second", critical = true))
        inbox.receive(Alert("a", "first again", critical = false))
        assertEquals(listOf("b", "a"), inbox.list().map { it.id })
        inbox.receive(Alert("c", "third", critical = false))
        assertEquals(listOf("b", "c"), inbox.list().map { it.id })
        assertTrue(inbox.acknowledge("b"))
        assertFalse(inbox.acknowledge("b"))
    }
}
