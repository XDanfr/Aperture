package me.xdan.aperture.mobile.ui.screens

import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import me.xdan.aperture.mobile.ui.components.CompanionEmphasizedType
import me.xdan.aperture.mobile.ui.components.ExpressiveShapeMedallion
import me.xdan.aperture.mobile.ui.components.ExpressiveWatermarkShape
import me.xdan.aperture.mobile.ui.components.deviceIcon
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import me.xdan.aperture.companion.protocol.CompanionProtocol
import me.xdan.aperture.mobile.data.DiscoveredTv
import me.xdan.aperture.mobile.data.PairingResult
import me.xdan.aperture.mobile.ui.CompanionViewModel

private const val LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"

private sealed interface PairStep {
    data object Choose : PairStep
    data object Discover : PairStep
    data class EnterCode(val tv: DiscoveredTv) : PairStep
    data object Manual : PairStep
}

/** pairing with a TV by QR code, network search, or typing the address and code */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PairingFlow(
    viewModel: CompanionViewModel,
    onPaired: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf<PairStep>(PairStep.Choose) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pendingAction?.invoke()
        else error = "Aperture Companion needs Nearby devices access to reach Aperture on your local network."
        pendingAction = null
    }
    /** Android 17 gates all LAN traffic behind ACCESS_LOCAL_NETWORK */
    fun withLocalNetwork(action: () -> Unit) {
        error = null
        if (Build.VERSION.SDK_INT < 37 ||
            ContextCompat.checkSelfPermission(context, LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED
        ) action() else {
            pendingAction = action
            permissionLauncher.launch(LOCAL_NETWORK)
        }
    }

    fun handle(result: PairingResult) {
        busy = false
        when (result) {
            PairingResult.Success -> onPaired()
            is PairingResult.Failure -> error = result.message
        }
    }

    fun scanQr() = withLocalNetwork {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .enableAutoZoom()
            .build()
        GmsBarcodeScanning.getClient(context, options).startScan()
            .addOnSuccessListener { barcode ->
                val invite = barcode.rawValue?.let(viewModel::parseInvite)
                if (invite == null) {
                    error = "That isn't an Aperture pairing code. Open Settings › Paired phones on your TV or computer."
                } else {
                    busy = true
                    scope.launch { handle(viewModel.pairWithInvite(invite)) }
                }
            }
            .addOnFailureListener {
                error = "The scanner couldn't start. Try finding it on the network instead."
            }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AnimatedContent(targetState = step, label = "pairStep") { current ->
            when (current) {
                PairStep.Choose -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "On your TV or computer, open Aperture and go to Settings › Paired phones (or Pair a phone during setup).",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    PairingOptionCard(
                        title = "Scan the code on screen",
                        subtitle = "Fastest · point your camera at the QR code",
                        icon = Icons.Rounded.QrCodeScanner,
                        shape = MaterialShapes.Cookie6Sided.toShape(),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        medallionColor = MaterialTheme.colorScheme.primary,
                        medallionContentColor = MaterialTheme.colorScheme.onPrimary,
                        enabled = !busy,
                        onClick = ::scanQr,
                    )
                    PairingOptionCard(
                        title = "Find devices on this network",
                        subtitle = "Discover Aperture automatically over Wi-Fi",
                        icon = Icons.Rounded.WifiFind,
                        shape = MaterialShapes.Clover4Leaf.toShape(),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        medallionColor = MaterialTheme.colorScheme.secondary,
                        medallionContentColor = MaterialTheme.colorScheme.onSecondary,
                        enabled = !busy,
                        onClick = { withLocalNetwork { step = PairStep.Discover } },
                    )
                    PairingOptionCard(
                        title = "Enter its address",
                        subtitle = "Type host, port, and 6-digit pairing code",
                        icon = Icons.Rounded.Keyboard,
                        shape = MaterialShapes.SoftBurst.toShape(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        medallionColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        medallionContentColor = MaterialTheme.colorScheme.onSurface,
                        enabled = !busy,
                        onClick = { withLocalNetwork { step = PairStep.Manual } },
                    )
                }

                PairStep.Discover -> DiscoverStep(
                    viewModel = viewModel,
                    busy = busy,
                    onBack = { step = PairStep.Choose },
                    onPick = { tv ->
                        busy = true
                        error = null
                        scope.launch {
                            when (val result = viewModel.requestPairing(tv)) {
                                PairingResult.Success -> { busy = false; step = PairStep.EnterCode(tv) }
                                is PairingResult.Failure -> { busy = false; error = result.message }
                            }
                        }
                    }
                )

                is PairStep.EnterCode -> CodeStep(
                    title = "Enter the code shown on ${current.tv.name}",
                    busy = busy,
                    onBack = { step = PairStep.Discover },
                    onSubmit = { code ->
                        busy = true
                        error = null
                        scope.launch {
                            handle(viewModel.pairWithCode(current.tv.host, current.tv.port, code, current.tv.tvId, current.tv.name))
                        }
                    }
                )

                PairStep.Manual -> ManualStep(
                    busy = busy,
                    onBack = { step = PairStep.Choose },
                    onSubmit = { host, port, code ->
                        busy = true
                        error = null
                        scope.launch { handle(viewModel.pairWithCode(host, port, code)) }
                    }
                )
            }
        }
        if (busy) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LoadingIndicator(Modifier.size(32.dp))
                Spacer(Modifier.width(8.dp))
                Text("Connecting…", style = MaterialTheme.typography.bodyMedium)
            }
        }
        error?.let {
            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.large) {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DiscoverStep(
    viewModel: CompanionViewModel,
    busy: Boolean,
    onBack: () -> Unit,
    onPick: (DiscoveredTv) -> Unit
) {
    val flow = remember { runCatching { viewModel.discoverTvs() }.getOrDefault(emptyFlow()) }
    val tvs by flow.collectAsState(initial = emptyList())
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StepHeader("Devices on this network", onBack)
        if (tvs.isEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 16.dp)) {
                LoadingIndicator(Modifier.size(40.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    "Looking for Aperture… Make sure it's open on your TV or computer and both are on the same network.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        tvs.forEach { tv ->
            Surface(
                onClick = { onPick(tv) },
                enabled = !busy,
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                    leadingContent = { Icon(deviceIcon(tv.deviceKind), contentDescription = null) },
                    headlineContent = { Text(tv.name) },
                    supportingContent = { Text(tv.host) }
                )
            }
        }
    }
}

@Composable
private fun PairingOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    shape: androidx.compose.ui.graphics.Shape,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    medallionColor: androidx.compose.ui.graphics.Color,
    medallionContentColor: androidx.compose.ui.graphics.Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(26.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))) {
            ExpressiveWatermarkShape(
                shape = shape,
                tint = contentColor.copy(alpha = 0.08f),
                size = 96.dp,
                rotationDegrees = 18f,
                modifier = Modifier.align(Alignment.BottomEnd).graphicsLayer {
                    translationX = 24.dp.toPx()
                    translationY = 24.dp.toPx()
                },
            )
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ExpressiveShapeMedallion(
                    shape = shape,
                    containerColor = medallionColor,
                    contentColor = medallionContentColor,
                    size = 46.dp,
                ) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = CompanionEmphasizedType.titleMediumEmphasized)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.78f),
                    )
                }
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = contentColor.copy(alpha = 0.7f),
                )
            }
        }
    }
}

@Composable
private fun StepHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.material3.IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun CodeStep(title: String, busy: Boolean, onBack: () -> Unit, onSubmit: (String) -> Unit) {
    var code by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StepHeader(title, onBack)
        OutlinedTextField(
            value = code,
            onValueChange = { value -> code = value.filter(Char::isDigit).take(CompanionProtocol.CODE_LENGTH) },
            label = { Text("6-digit code") },
            singleLine = true,
            textStyle = MaterialTheme.typography.headlineSmall,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        LaunchedEffect(code) {
            if (code.length == CompanionProtocol.CODE_LENGTH && !busy) onSubmit(code)
        }
        Button(
            onClick = { onSubmit(code) },
            enabled = !busy && code.length == CompanionProtocol.CODE_LENGTH,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Pair") }
    }
}

@Composable
private fun ManualStep(busy: Boolean, onBack: () -> Unit, onSubmit: (String, Int, String) -> Unit) {
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf(CompanionProtocol.DEFAULT_PORT.toString()) }
    var code by remember { mutableStateOf("") }
    val valid = host.isNotBlank() && port.toIntOrNull() in 1..65_535 && code.length == CompanionProtocol.CODE_LENGTH
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StepHeader("Enter its address", onBack)
        Text(
            "Settings › Paired phones in Aperture shows its address under the code.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = host, onValueChange = { host = it.trim() }, label = { Text("IP address") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = port, onValueChange = { port = it.filter(Char::isDigit).take(5) }, label = { Text("Port") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = code, onValueChange = { code = it.filter(Char::isDigit).take(CompanionProtocol.CODE_LENGTH) },
            label = { Text("6-digit code") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = { onSubmit(host, port.toInt(), code) }, enabled = valid && !busy, modifier = Modifier.fillMaxWidth()) {
            Text("Pair")
        }
    }
}
