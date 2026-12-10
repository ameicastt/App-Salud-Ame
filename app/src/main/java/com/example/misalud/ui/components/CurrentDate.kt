package com.example.misalud.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/** Refresca Hoy al volver a la app y si la pantalla permanece abierta durante medianoche. */
@Composable
fun rememberCurrentDate(): LocalDate {
    val owner = LocalLifecycleOwner.current
    val date by produceState(initialValue = LocalDate.now(), key1 = owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) value = LocalDate.now()
        }
        owner.lifecycle.addObserver(observer)
        try {
            while (isActive) {
                value = LocalDate.now()
                delay(60_000)
            }
        } finally {
            owner.lifecycle.removeObserver(observer)
        }
    }
    return date
}
