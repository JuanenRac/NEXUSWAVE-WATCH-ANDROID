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

    @Test
    fun emptyInboxHasNothingToListOrAcknowledge() {
        val inbox = AlertInbox()
        assertTrue(inbox.list().isEmpty())
        assertFalse(inbox.acknowledge("missing"))
    }

    @Test
    fun overflowDropsTheOldestNonCriticalAlertFirst() {
        val inbox = AlertInbox(limit = 2)
        inbox.receive(Alert("c1", "critical", critical = true))
        inbox.receive(Alert("n1", "old", critical = false))
        inbox.receive(Alert("n2", "new", critical = false))
        assertEquals(listOf("c1", "n2"), inbox.list().map { it.id })
    }

    @Test
    fun overflowOfOnlyCriticalAlertsDropsTheOldest() {
        val inbox = AlertInbox(limit = 2)
        inbox.receive(Alert("c1", "one", critical = true))
        inbox.receive(Alert("c2", "two", critical = true))
        inbox.receive(Alert("c3", "three", critical = true))
        assertEquals(listOf("c3", "c2"), inbox.list().map { it.id })
    }

    @Test
    fun limitIsNeverExceeded() {
        val inbox = AlertInbox(limit = 5)
        for (i in 1..50) inbox.receive(Alert("a$i", "m$i", critical = i % 3 == 0))
        assertEquals(5, inbox.list().size)
    }

    @Test
    fun repeatedIdRefreshesContentAndPosition() {
        val inbox = AlertInbox(limit = 2)
        inbox.receive(Alert("a", "first", critical = false))
        inbox.receive(Alert("b", "second", critical = false))
        inbox.receive(Alert("a", "updated", critical = false))
        assertEquals(listOf("a", "b"), inbox.list().map { it.id })
        assertEquals("updated", inbox.list().first().message)
        inbox.receive(Alert("c", "third", critical = false))
        assertEquals(listOf("c", "a"), inbox.list().map { it.id })
    }

    @Test
    fun repeatedIdCanBecomeCritical() {
        val inbox = AlertInbox()
        inbox.receive(Alert("a", "plain", critical = false))
        inbox.receive(Alert("b", "plain", critical = false))
        inbox.receive(Alert("a", "now urgent", critical = true))
        assertEquals(2, inbox.list().size)
        assertEquals("a", inbox.list().first().id)
        assertTrue(inbox.list().first().critical)
    }

    @Test
    fun limitOfOneKeepsTheNewestAmongEqualAlerts() {
        val inbox = AlertInbox(limit = 1)
        inbox.receive(Alert("a", "one", critical = false))
        inbox.receive(Alert("b", "two", critical = false))
        assertEquals(listOf("b"), inbox.list().map { it.id })
    }

    @Test
    fun aFullInboxOfCriticalAlertsDropsALaterNonCriticalOne() {
        val inbox = AlertInbox(limit = 1)
        inbox.receive(Alert("a", "one", critical = true))
        inbox.receive(Alert("b", "two", critical = false))
        assertEquals(listOf("a"), inbox.list().map { it.id })
    }

    @Test
    fun limitOfZeroKeepsNothing() {
        val inbox = AlertInbox(limit = 0)
        inbox.receive(Alert("a", "one", critical = true))
        assertTrue(inbox.list().isEmpty())
    }

    @Test
    fun acknowledgedAlertFreesItsSlot() {
        val inbox = AlertInbox(limit = 2)
        inbox.receive(Alert("a", "one", critical = false))
        inbox.receive(Alert("b", "two", critical = false))
        assertTrue(inbox.acknowledge("a"))
        inbox.receive(Alert("c", "three", critical = false))
        assertEquals(listOf("c", "b"), inbox.list().map { it.id })
    }

    @Test
    fun sameCriticalityListsNewestFirst() {
        val inbox = AlertInbox()
        inbox.receive(Alert("a", "1", critical = false))
        inbox.receive(Alert("b", "2", critical = false))
        inbox.receive(Alert("c", "3", critical = false))
        assertEquals(listOf("c", "b", "a"), inbox.list().map { it.id })
    }
}
