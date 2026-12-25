// NEXUSWAVE-WATCH-ANDROID - the screens of the watch.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave.watch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import nexuswave.watch.Address
import nexuswave.watch.Alarm
import nexuswave.watch.AlarmCatalogue
import nexuswave.watch.Outcome
import nexuswave.watch.PinnedTransport
import nexuswave.watch.Problem
import nexuswave.watch.ServerClient
import nexuswave.watch.Summary
import nexuswave.watch.WatchThemes
import nexuswave.watch.mayAcknowledge
import nexuswave.watch.parseAddress
import nexuswave.watch.peekFingerprint
import nexuswave.watch.readableFingerprint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The colours of the chosen theme. */
internal class Look(val bg: Color, val text: Color, val muted: Color, val accent: Color, val onAccent: Color, val warn: Color, val error: Color)

internal val LocalLook = staticCompositionLocalOf<Look> { error("no theme") }

private fun themeName(id: String): Int = when (id) {
    "silver" -> R.string.theme_silver
    "ocean" -> R.string.theme_ocean
    "forest" -> R.string.theme_forest
    "amber" -> R.string.theme_amber
    "violet" -> R.string.theme_violet
    "ruby" -> R.string.theme_ruby
    "graphite" -> R.string.theme_graphite
    "contrast-dark" -> R.string.theme_contrast
    else -> R.string.theme_nexuswave
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = Store(applicationContext)
        setContent {
            var chosen by remember { mutableStateOf(store.theme) }
            val theme = WatchThemes.resolve(chosen)
            val look = Look(Color(theme.bg), Color(theme.text), Color(theme.muted), Color(theme.accent), Color(theme.onAccent), Color(theme.warn), Color(theme.error))
            val colors = ColorScheme(
                primary = look.accent, onPrimary = look.onAccent, background = look.bg, onBackground = look.text, onSurface = look.text, error = look.error,
            )
            MaterialTheme(colorScheme = colors) {
                CompositionLocalProvider(LocalLook provides look) {
                    Box(modifier = Modifier.fillMaxSize().background(look.bg)) {
                        Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 40.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("NEXUSWAVE", color = look.accent)
                            // A session that arrives from the phone, or is taken back, starts the screen afresh.
                            key(PhoneChanges.count) { App(store) }
                            val name = stringResource(themeName(theme.id))
                            Button(
                                onClick = {
                                    chosen = WatchThemes.next(theme.id).id
                                    store.theme = chosen
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(stringResource(R.string.theme, name), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun App(store: Store) {
    val scope = rememberCoroutineScope()
    var address by remember { mutableStateOf(store.address) }
    var fingerprint by remember { mutableStateOf(store.fingerprint) }
    var offered by remember { mutableStateOf<Pair<Address, String>?>(null) }
    var token by remember { mutableStateOf(store.token()) }
    var user by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var needsCode by remember { mutableStateOf(false) }
    var summary by remember { mutableStateOf<Summary?>(null) }
    var problem by remember { mutableStateOf<Problem?>(null) }
    var busy by remember { mutableStateOf(false) }
    var role by remember(token) { mutableStateOf<String?>(null) }
    var asking by remember(token) { mutableStateOf<Alarm?>(null) }

    fun client(): ServerClient? = parseAddress(address)?.let { ServerClient(PinnedTransport(it, fingerprint)) }

    fun work(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        problem = null
        scope.launch {
            try {
                block()
            } finally {
                busy = false
            }
        }
    }

    suspend fun reload() {
        val held = token ?: return
        val server = client() ?: return
        when (val result = withContext(Dispatchers.IO) { server.read(held) }) {
            is Outcome.Ok -> {
                summary = result.value
                // A read token has no account to ask about.
                role = if (store.isAccount) withContext(Dispatchers.IO) { server.role(held) } else null
            }
            is Outcome.Failed -> {
                problem = result.problem
                // Old figures are not left on the screen as if they were current.
                summary = null
                if (result.problem == Problem.SIGNED_OUT) {
                    store.drop()
                    token = null
                }
            }
        }
    }

    fun refresh() = work { reload() }

    fun acknowledge(alarm: Alarm) = work {
        val held = token ?: return@work
        val server = client() ?: return@work
        val result = withContext(Dispatchers.IO) { server.acknowledge(held, alarm) }
        reload()
        if (result is Outcome.Failed) problem = result.problem
    }

    fun forget() {
        store.forget()
        address = ""
        fingerprint = ""
        offered = null
        token = null
        summary = null
        problem = null
        needsCode = false
    }

    LaunchedEffect(token) { if (token != null) refresh() }

    val look = LocalLook.current
    problem?.let { Line(stringResource(messageOf(it)), look.warn) }
    if (busy) Line(stringResource(R.string.working))

    when {
        token != null -> {
            if (store.phoneIssued != null) Line(stringResource(R.string.from_phone), look.muted)
            val pending = asking
            if (pending != null) {
                val title = AlarmCatalogue.title(pending.code, stringResource(R.string.catalogue_language))
                Line(stringResource(R.string.acknowledge_confirm, title, pending.node))
                Action(R.string.confirm) {
                    asking = null
                    acknowledge(pending)
                }
                Action(R.string.cancel) { asking = null }
                return
            }
            val acknowledging: ((Alarm) -> Unit)? = if (mayAcknowledge(role)) ({ alarm: Alarm -> asking = alarm }) else null
            summary?.let { SummaryView(it, acknowledging) }
            Action(R.string.refresh) { refresh() }
            Action(R.string.sign_out) {
                work {
                    val held = token
                    val server = client()
                    // A session of the phone is only forgotten here: ending it on the server would sign the phone out.
                    if (held != null && server != null && store.phoneIssued == null) withContext(Dispatchers.IO) { server.signOut(held) }
                    store.drop()
                    token = null
                    summary = null
                }
            }
        }
        fingerprint.isEmpty() -> {
            Line(stringResource(R.string.not_connected))
            val shown = offered
            if (shown == null) {
                Field(R.string.server_address, address, KeyboardType.Uri) { address = it }
                Action(R.string.check_certificate) {
                    val parsed = parseAddress(address)
                    if (parsed == null) {
                        problem = Problem.ADDRESS
                    } else {
                        work {
                            val seen = withContext(Dispatchers.IO) { peekFingerprint(parsed) }
                            if (seen == null) problem = Problem.UNREACHABLE else offered = parsed to seen
                        }
                    }
                }
            } else {
                Line(stringResource(R.string.certificate_compare))
                Text(readableFingerprint(shown.second), color = look.text, fontSize = 12.sp, textAlign = TextAlign.Center)
                Action(R.string.certificate_matches) {
                    store.trust(address.trim(), shown.second)
                    fingerprint = shown.second
                    offered = null
                }
                Action(R.string.change_server) { offered = null }
            }
        }
        else -> {
            Line(stringResource(R.string.not_connected))
            Field(R.string.user, user, KeyboardType.Ascii) { user = it }
            Field(R.string.password_or_token, secret, KeyboardType.Password, hidden = true) { secret = it }
            if (needsCode) Field(R.string.code, code, KeyboardType.Number) { code = it }
            Action(R.string.sign_in) {
                work {
                    val server = client() ?: return@work
                    when (val result = withContext(Dispatchers.IO) { server.signIn(user, secret, code) }) {
                        is Outcome.Ok -> {
                            store.keep(result.value, user.isNotBlank())
                            secret = ""
                            needsCode = false
                            token = result.value
                        }
                        is Outcome.Failed -> {
                            problem = result.problem
                            if (result.problem == Problem.CODE_REQUIRED) needsCode = true
                        }
                    }
                    code = ""
                }
            }
            Action(R.string.change_server) { forget() }
        }
    }
    if (token != null && problem == Problem.CERTIFICATE) Action(R.string.change_server) { forget() }
}

private fun messageOf(problem: Problem): Int = when (problem) {
    Problem.ADDRESS -> R.string.error_address
    Problem.UNREACHABLE -> R.string.error_unreachable
    Problem.CERTIFICATE -> R.string.error_certificate
    Problem.NOT_THIS_SERVER -> R.string.error_not_server
    Problem.CREDENTIALS -> R.string.error_credentials
    Problem.CODE_REQUIRED -> R.string.error_code_required
    Problem.BAD_CODE -> R.string.error_bad_code
    Problem.TOO_MANY -> R.string.error_too_many
    Problem.SIGNED_OUT -> R.string.error_signed_out
    Problem.FORBIDDEN -> R.string.error_forbidden
    Problem.ALARM_GONE -> R.string.error_alarm_gone
}

@Composable
internal fun Line(text: String, color: Color = LocalLook.current.text) {
    Text(text, color = color, textAlign = TextAlign.Center)
}

@Composable
internal fun Action(label: Int, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(label), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    }
}

@Composable
private fun Field(label: Int, value: String, keyboard: KeyboardType, hidden: Boolean = false, onChange: (String) -> Unit) {
    // A secret is covered until the eye under it is pressed.
    var shown by remember { mutableStateOf(false) }
    val look = LocalLook.current
    Line(stringResource(label), look.muted)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = TextStyle(color = look.text, fontSize = 14.sp, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(look.text),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, autoCorrectEnabled = false),
        visualTransformation = if (hidden && !shown) PasswordVisualTransformation() else VisualTransformation.None,
        modifier = Modifier.fillMaxWidth().border(1.dp, look.muted).padding(8.dp),
    )
    if (hidden) {
        Image(
            painter = painterResource(if (shown) R.drawable.ic_eye_off else R.drawable.ic_eye),
            contentDescription = stringResource(if (shown) R.string.hide_secret else R.string.show_secret),
            colorFilter = ColorFilter.tint(look.text),
            modifier = Modifier.clickable(role = Role.Button) { shown = !shown }.padding(8.dp).size(24.dp),
        )
    }
}
