package com.clockweather.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.clockweather.app.R
import com.clockweather.app.widget.Snapshot
import com.clockweather.app.widget.WidgetRenderer
import com.clockweather.core.widget.WidgetSettings
import kotlinx.coroutines.delay

/**
 * Settings: the widget as it looks with the current options, pinned above the scrolling options, so every change can be judged at once.
 * Same renderer as the home-screen widget. Tap the small button to collapse it when the screen is needed for options.
 */
@Composable
fun SettingsPreview(settings: WidgetSettings) {
    val ctx = LocalContext.current
    val density = LocalDensity.current.density
    var open by remember { mutableStateOf(true) }
    var dark by remember { mutableStateOf(true) }
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); tick++ } }
    val wDp = 300; val hDp = 150
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.preview_title), style = MaterialTheme.typography.titleSmall)
            Row {
                if (open) TextButton({ dark = !dark }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(if (dark) R.string.wall_light else R.string.wall_dark)) }
                TextButton({ open = !open }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(if (open) R.string.preview_hide else R.string.preview_show)) }
            }
        }
        if (open) {
            val bmp = remember(settings, tick, dark) {
                WidgetRenderer.render(ctx, (wDp * density).toInt(), (hDp * density).toInt(), density, Snapshot.build(ctx))
            }
            val wall = if (dark) Brush.verticalGradient(listOf(Color(0xFF1B2A44), Color(0xFF3B5B7E), Color(0xFFE08A4D)))
            else Brush.verticalGradient(listOf(Color(0xFFBFE3F2), Color(0xFFF4EBD8), Color(0xFFFFD9A8)))
            Box(Modifier.fillMaxWidth().height((hDp + 16).dp).clip(RoundedCornerShape(20.dp)).background(wall), contentAlignment = Alignment.Center) {
                Image(bmp.asImageBitmap(), contentDescription = stringResource(R.string.preview_description), modifier = Modifier.height(hDp.dp))
            }
        }
    }
}
