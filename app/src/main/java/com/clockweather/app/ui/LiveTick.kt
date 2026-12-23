package com.clockweather.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay

/**
 * A "now" that is never stale: it changes when the app comes back to the foreground (so the clock shows the exact time on the very first frame,
 * not the time it was last seen), at every full minute (so a minute change is shown at once), and at least every [maxPeriodMs].
 * Pure rendering inputs keyed on it redraw the in-app widget preview.
 */
@Composable
fun rememberLiveTick(maxPeriodMs: Long = 15_000L): Long {
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) tick = System.currentTimeMillis() }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    LaunchedEffect(maxPeriodMs) {
        while (true) {
            val now = System.currentTimeMillis()
            val toMinute = 60_000L - now % 60_000L + 50L // a moment after the minute changes
            delay(minOf(maxPeriodMs, toMinute))
            tick = System.currentTimeMillis()
        }
    }
    return tick
}
