// NEXUSWAVE-WATCH-ANDROID - alerts waiting on the watch.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package nexuswave.watch

data class Alert(val id: String, val message: String, val critical: Boolean)

/** Keeps the newest alerts without repeating one, critical alerts first. */
class AlertInbox(private val limit: Int = 20) {
    private val alerts = LinkedHashMap<String, Alert>()

    fun receive(alert: Alert) {
        alerts.remove(alert.id)
        alerts[alert.id] = alert
        while (alerts.size > limit) {
            alerts.remove((alerts.values.firstOrNull { !it.critical } ?: alerts.values.first()).id)
        }
    }

    fun acknowledge(id: String): Boolean = alerts.remove(id) != null

    fun list(): List<Alert> = alerts.values.reversed().sortedByDescending { it.critical }
}
