package me.xdan.aperture.mobile.ui.screens

import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import me.xdan.aperture.mobile.data.DiscoveredMobileJellyfinServer
import me.xdan.aperture.mobile.data.MobileJellyfinUser
import me.xdan.aperture.mobile.data.MobileQuickConnectSession
import me.xdan.aperture.mobile.ui.CompanionViewModel
import me.xdan.aperture.mobile.ui.components.CompanionEmphasizedType
import me.xdan.aperture.mobile.ui.components.ExpressiveShapeMedallion
import me.xdan.aperture.mobile.ui.components.bentoGroupShape

private const val JF_LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"

private sealed interface JfSignInStep {
    data object PickServer : JfSignInStep
    data class SignIn(val serverUrl: String, val serverName: String, val prefillUser: String = "") : JfSignInStep
}

/**
 * M3 Expressive direct Jellyfin sign-in sheet matching PC/TV's server discovery flow:
 * lists LAN servers for quick pairing, accepts manual URLs, shows public user chips,
 * and supports both password and Quick Connect sign-in
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MobileJellyfinSignInSheet(
    viewModel: CompanionViewModel,
    initialServerUrl: String = "",
    initialServerName: String = "Jellyfin",
    initialUsername: String = "",
    onSignedIn: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val discovered = remember { mutableStateListOf<DiscoveredMobileJellyfinServer>() }
    var scanning by remember { mutableStateOf(false) }
    var scanJob by remember { mutableStateOf<Job?>(null) }
    var step by remember {
        mutableStateOf<JfSignInStep>(
            if (initialServerUrl.isNotBlank()) JfSignInStep.SignIn(initialServerUrl, initialServerName, initialUsername)
            else JfSignInStep.PickServer
        )
    }
    var manualUrl by remember { mutableStateOf(initialServerUrl) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun startDiscovery() {
        scanJob?.cancel()
        discovered.clear()
        error = null
        scanJob = scope.launch {
            scanning = true
            runCatching {
                viewModel.discoverJellyfinServers().collect { server ->
                    if (discovered.none { it.id == server.id }) discovered.add(server)
                }
            }
            scanning = false
        }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startDiscovery()
        else error = "Aperture needs Nearby devices permission to discover Jellyfin on your network."
    }

    fun requestDiscovery() {
        if (Build.VERSION.SDK_INT < 37 ||
            ContextCompat.checkSelfPermission(context, JF_LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED
        ) startDiscovery()
        else permLauncher.launch(JF_LOCAL_NETWORK)
    }

    LaunchedEffect(Unit) {
        if (step is JfSignInStep.PickServer) requestDiscovery()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ExpressiveShapeMedallion(
                    shape = MaterialShapes.Cookie6Sided.toShape(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    size = 42.dp
                ) {
                    Icon(Icons.Rounded.Dns, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text("Sign in to Jellyfin", style = CompanionEmphasizedType.titleEmphasized)
                    Text(
                        "Stream directly on this phone with synced watch progress",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedContent(targetState = step, label = "jfSignIn") { current ->
                when (current) {
                    JfSignInStep.PickServer -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Available on your network",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(onClick = ::requestDiscovery, enabled = !scanning) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (scanning) "Scanning…" else "Scan")
                            }
                        }

                        if (scanning && discovered.isEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                LoadingIndicator(Modifier.size(28.dp))
                                Text(
                                    "Looking for Jellyfin servers…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (discovered.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                discovered.forEachIndexed { idx, srv ->
                                    Surface(
                                        onClick = {
                                            error = null
                                            step = JfSignInStep.SignIn(srv.address, srv.name)
                                        },
                                        shape = bentoGroupShape(idx, discovered.size, outer = 20.dp, inner = 6.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        ListItem(
                                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                            leadingContent = { Icon(Icons.Rounded.Dns, contentDescription = null) },
                                            headlineContent = { Text(srv.name, style = CompanionEmphasizedType.titleMediumEmphasized) },
                                            supportingContent = { Text(srv.address) }
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            "Or enter server address manually",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = manualUrl,
                            onValueChange = { manualUrl = it },
                            label = { Text("Server address") },
                            placeholder = { Text("http://192.168.1.20:8096") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                busy = true
                                error = null
                                scope.launch {
                                    viewModel.probeJellyfinServer(manualUrl)
                                        .onSuccess { (normalised, name) ->
                                            busy = false
                                            step = JfSignInStep.SignIn(normalised, name)
                                        }
                                        .onFailure {
                                            busy = false
                                            error = it.message ?: "Couldn't reach server"
                                        }
                                }
                            },
                            enabled = manualUrl.isNotBlank() && !busy,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Text(if (busy) "Connecting…" else "Continue", style = CompanionEmphasizedType.labelEmphasized)
                        }
                    }

                    is JfSignInStep.SignIn -> ServerCredentialsStep(
                        viewModel = viewModel,
                        serverUrl = current.serverUrl,
                        serverName = current.serverName,
                        initialUsername = current.prefillUser,
                        onBack = {
                            error = null
                            step = JfSignInStep.PickServer
                            requestDiscovery()
                        },
                        onSignedIn = onSignedIn,
                        onError = { error = it }
                    )
                }
            }

            error?.let { msg ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        msg,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ServerCredentialsStep(
    viewModel: CompanionViewModel,
    serverUrl: String,
    serverName: String,
    initialUsername: String,
    onBack: () -> Unit,
    onSignedIn: () -> Unit,
    onError: (String?) -> Unit
) {
    val scope = rememberCoroutineScope()
    var publicUsers by remember { mutableStateOf<List<MobileJellyfinUser>>(emptyList()) }
    var username by remember { mutableStateOf(initialUsername) }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var qcSession by remember { mutableStateOf<MobileQuickConnectSession?>(null) }

    LaunchedEffect(serverUrl) {
        viewModel.fetchJellyfinPublicUsers(serverUrl, serverName)
            .onSuccess { publicUsers = it }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(Modifier.weight(1f)) {
                Text(serverName, style = CompanionEmphasizedType.titleMediumEmphasized)
                Text(serverUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (qcSession != null) {
            val activeQc = qcSession!!
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Quick Connect code", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        activeQc.code,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "Approve this code in Jellyfin › Dashboard › Quick Connect",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                    TextButton(onClick = { qcSession = null }) { Text("Cancel Quick Connect") }
                }
            }
        } else {
            if (publicUsers.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Profiles", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        publicUsers.forEach { user ->
                            FilterChip(
                                selected = username.equals(user.name, ignoreCase = true),
                                onClick = {
                                    onError(null)
                                    if (user.isSignedIn) {
                                        busy = true
                                        scope.launch {
                                            val ok = viewModel.switchJellyfinProfile(user.id)
                                            busy = false
                                            if (ok) onSignedIn() else username = user.name
                                        }
                                    } else {
                                        username = user.name
                                    }
                                },
                                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(user.name) },
                                shape = CircleShape
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    busy = true
                    onError(null)
                    scope.launch {
                        viewModel.signInJellyfinNow(serverUrl, username, password)
                            .onSuccess {
                                busy = false
                                onSignedIn()
                            }
                            .onFailure {
                                busy = false
                                onError(it.message ?: "Sign-in failed")
                            }
                    }
                },
                enabled = username.isNotBlank() && !busy,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(if (busy) "Signing in…" else "Sign in", style = CompanionEmphasizedType.labelEmphasized)
            }
            OutlinedButton(
                onClick = {
                    busy = true
                    onError(null)
                    scope.launch {
                        viewModel.startQuickConnect(serverUrl)
                            .onSuccess { qc ->
                                busy = false
                                qcSession = qc
                                viewModel.awaitQuickConnect(qc)
                                    .onSuccess { onSignedIn() }
                                    .onFailure { err ->
                                        qcSession = null
                                        onError(err.message ?: "Quick Connect failed")
                                    }
                            }
                            .onFailure {
                                busy = false
                                onError(it.message ?: "Quick Connect unavailable")
                            }
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Use Quick Connect")
            }
        }
    }
}
