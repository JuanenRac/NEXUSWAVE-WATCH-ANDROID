// NEXUSWAVE-WATCH-ANDROID - what is shown once signed in.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave.watch

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import nexuswave.watch.Summary

@Composable
internal fun SummaryView(summary: Summary) {
    if (summary.simulated) Line(stringResource(R.string.simulated), Color.LightGray)
    if (summary.total == 0) {
        Line(stringResource(R.string.no_data))
    } else {
        Line(stringResource(R.string.nodes_online, summary.online, summary.total))
        if (summary.alerts.isEmpty()) Line(stringResource(R.string.no_alerts))
    }
    summary.alerts.forEach { Line(stringResource(R.string.node_offline, it.message), Color(0xFFFF5252)) }
    summary.levels.forEach { Line("${it.node}: ${"%.1f".format(it.dbfs)} dBFS", Color.LightGray) }
}
