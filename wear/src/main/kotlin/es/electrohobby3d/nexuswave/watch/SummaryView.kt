// NEXUSWAVE-WATCH-ANDROID - what is shown once signed in.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave.watch

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import nexuswave.watch.Alarm
import nexuswave.watch.AlarmCatalogue
import nexuswave.watch.ChainState
import nexuswave.watch.Summary

private fun legText(leg: String): Int = if (leg == "main") R.string.leg_main else R.string.leg_backup

private fun healthText(health: String): Int = when (health) {
    "ok" -> R.string.health_ok
    "degraded" -> R.string.health_degraded
    "failed" -> R.string.health_failed
    else -> R.string.health_unknown
}

/** [onAcknowledge] is null when the account may not acknowledge; the button then does not appear. */
@Composable
internal fun SummaryView(summary: Summary, onAcknowledge: ((Alarm) -> Unit)?) {
    val look = LocalLook.current
    if (summary.simulated) Line(stringResource(R.string.simulated), look.muted)
    if (summary.total == 0) {
        Line(stringResource(R.string.no_data))
    } else {
        Line(stringResource(R.string.nodes_online, summary.online, summary.total))
        if (summary.alerts.isEmpty() && summary.alarms.isNullOrEmpty()) Line(stringResource(R.string.no_alerts))
    }
    summary.alerts.forEach { Line(stringResource(R.string.node_offline, it.message), look.error) }
    val alarms = summary.alarms.orEmpty()
    if (alarms.isNotEmpty()) Line(stringResource(R.string.alarms), look.accent)
    val language = stringResource(R.string.catalogue_language)
    alarms.forEach { alarm ->
        val color = when (alarm.severity) {
            "critical" -> look.error
            "warning" -> look.warn
            else -> look.text
        }
        Line(stringResource(R.string.alarm_line, alarm.node, AlarmCatalogue.title(alarm.code, language)), color)
        if (alarm.acknowledged) {
            Line(stringResource(R.string.acknowledged), look.muted)
        } else if (onAcknowledge != null) {
            Action(R.string.acknowledge) { onAcknowledge(alarm) }
        }
    }
    summary.chains.orEmpty().forEach { ChainLines(it) }
    summary.levels.forEach { Line("${it.node}: ${"%.1f".format(it.dbfs)} dBFS ${it.ps}".trim(), look.muted) }
}

@Composable
private fun ChainLines(chain: ChainState) {
    val look = LocalLook.current
    val mode = stringResource(if (chain.manual) R.string.mode_manual else R.string.mode_automatic)
    Line(stringResource(R.string.chain_line, chain.id, stringResource(legText(chain.active)), mode), look.accent)
    if (chain.locked) Line(stringResource(R.string.chain_locked), look.error)
    chain.legs.forEach { (leg, health) -> Line(stringResource(R.string.leg_line, stringResource(legText(leg)), stringResource(healthText(health))), look.muted) }
}
