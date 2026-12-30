package me.xdan.aperture.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import me.xdan.aperture.ui.platform.Dialog
import androidx.compose.ui.window.DialogProperties
import me.xdan.aperture.ui.component.expressive.ExpressiveFilledButton
import me.xdan.aperture.ui.component.expressive.ExpressiveOutlinedButton
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import me.xdan.aperture.ui.theme.ApertureTheme

@Composable
fun SponsorPromptDialog(
    onSponsor: () -> Unit,
    onVerify: () -> Unit,
    onDismiss: () -> Unit
) {
    val dismissRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(80)
        runCatching { dismissRequester.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.width(620.dp),
            shape = ApertureTheme.shapes.dialog,
            colors = SurfaceDefaults.colors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(ApertureTheme.spacing.large),
                verticalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.medium)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.width(ApertureTheme.spacing.medium))
                    Column {
                        Text("Enjoying Aperture?", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Help keep independent development going",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                }

                Text(
                    "Aperture is free and open source, with no ads or subscriptions. " +
                        "If you would like to support its development and help keep it that way, " +
                        "you can sponsor XDanfr on GitHub. Even a $1 sponsorship removes these " +
                        "popups permanently after your account is verified.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.84f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    ExpressiveOutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.focusRequester(dismissRequester)
                    ) {
                        Text("Not now")
                    }
                    Spacer(Modifier.width(ApertureTheme.spacing.small))
                    ExpressiveOutlinedButton(onClick = onVerify) {
                        Text("I already sponsor")
                    }
                    Spacer(Modifier.width(ApertureTheme.spacing.small))
                    ExpressiveFilledButton(onClick = onSponsor) {
                        Text("Sponsor on GitHub")
                    }
                }
            }
        }
    }
}
