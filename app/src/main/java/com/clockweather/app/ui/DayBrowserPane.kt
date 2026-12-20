package com.clockweather.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.RowScope
import com.clockweather.app.R
import com.clockweather.app.data.CalendarSource
import com.clockweather.app.widget.RenderState
import com.clockweather.core.hebrew.DayBrowser
import com.clockweather.core.hebrew.DayInfo
import com.clockweather.core.widget.WidgetSettings
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The day browser (inside the "Date and holidays" card): pick any day, step by day or week, and see its Gregorian and Hebrew date, holidays,
 * weekly portion, Omer, candle lighting / end of Shabbat or holiday / fast times, sun times and calendar events, then the notable days after it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayBrowserPane(st: RenderState, settings: WidgetSettings) {
    val ctx = LocalContext.current
    val hebrew = st.hebrew
    val today = st.now.atZone(st.zone).toLocalDate()
    var epochDay by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val date = LocalDate.ofEpochDay(epochDay)
    fun go(d: LocalDate) { epochDay = d.toEpochDay() }
    var showPicker by remember { mutableStateOf(false) }
    val place = settings.places.firstOrNull { it.id == settings.activePlaceId } ?: settings.places.firstOrNull()
    val lat = place?.lat ?: 0.0; val lon = place?.lon ?: 0.0
    val describe = remember(settings.inIsrael, settings.use24h, place?.id, hebrew) { { d: LocalDate -> DayBrowser.describe(d, lat, lon, st.zone, settings.inIsrael, hebrew, settings.use24h, place != null) } }
    val info = remember(date, describe) { describe(date) }
    val ahead = remember(date, describe) { DayBrowser.upcoming(date.plusDays(1), 20, 150, describe) }

    @Composable fun RowScope.Step(label: Int, days: Long) =
        OutlinedButton(onClick = { go(DayBrowser.shift(date, days)) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp)) { Text(stringResource(label), style = MaterialTheme.typography.labelMedium) }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Step(R.string.day_prev_week, -7); Step(R.string.day_prev, -1); Step(R.string.day_next, 1); Step(R.string.day_next_week, 7) }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(onClick = { go(today) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text(stringResource(R.string.day_today)) }
        OutlinedButton(onClick = { showPicker = true }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text(stringResource(R.string.day_pick)) }
    }
    if (showPicker) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = { TextButton(onClick = { picker.selectedDateMillis?.let { go(DayBrowser.shift(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate(), 0)) }; showPicker = false }) { Text(stringResource(R.string.day_pick_ok)) } },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(state = picker) }
    }

    DayCard(info, hebrew, highlight = true)
    if (place == null) Text(stringResource(R.string.day_no_place), style = MaterialTheme.typography.bodySmall)

    // calendar events of that day (only with the calendar permission)
    val events by produceState(emptyList<com.clockweather.core.agenda.AgendaEvent>(), date, settings.agendaCalendarIds) {
        value = if (!CalendarSource.granted(ctx)) emptyList() else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val from = date.atStartOfDay(st.zone).toInstant().toEpochMilli(); val to = date.plusDays(1).atStartOfDay(st.zone).toInstant().toEpochMilli()
            CalendarSource.range(ctx, settings.agendaCalendarIds, from, to, st.zone, 40).filter { it.startMs < to && it.endMs > from }
        }
    }
    if (events.isNotEmpty()) {
        Text(stringResource(R.string.day_events), style = MaterialTheme.typography.titleMedium)
        val tf = DateTimeFormatter.ofPattern(if (settings.use24h) "HH:mm" else "h:mm a", Locale.ENGLISH)
        events.forEach { e ->
            val t = if (e.allDay) stringResource(R.string.day_all_day) else tf.format(Instant.ofEpochMilli(e.startMs).atZone(st.zone))
            Text("$t · ${e.title}", style = MaterialTheme.typography.bodyLarge)
        }
    }

    Text(stringResource(R.string.day_ahead), style = MaterialTheme.typography.titleMedium)
    if (ahead.isEmpty()) Text(stringResource(R.string.day_none_ahead), style = MaterialTheme.typography.bodyMedium)
    ahead.forEach { d -> DayCard(d, hebrew, highlight = false, modifier = Modifier.clickable(role = Role.Button) { go(d.date) }) }
}

@Composable
private fun DayCard(d: DayInfo, hebrew: Boolean, highlight: Boolean, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(d.gregorian, style = if (highlight) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall)
        Text(d.hebrewDate, style = MaterialTheme.typography.bodyMedium)
        if (d.holidays.isNotEmpty()) Text("✡ " + d.holidays.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
        d.parsha?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        d.omer?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        d.times.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        if (highlight) d.sun?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}
