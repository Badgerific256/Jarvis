package com.jarvis.assistant

import android.util.Log
import java.util.concurrent.ConcurrentHashMap

/**
 * In-memory health signals for independent failure domains.
 *
 * This deliberately does not collapse process crashes, Accessibility availability,
 * gesture dispatch, and model connectivity into one generic "Jarvis failed" state.
 * CrashReporter remains responsible for persisted process-exit/crash reports.
 */
object ReliabilityDiagnostics {
    enum class Component { ACCESSIBILITY, GESTURE, MODEL }
    enum class State { HEALTHY, DEGRADED, UNAVAILABLE, FAILED }

    data class Signal(
        val component: Component,
        val state: State,
        val detail: String,
        val updatedAtMillis: Long,
    )

    private val signals = ConcurrentHashMap<Component, Signal>()

    fun record(component: Component, state: State, detail: String) {
        val signal = Signal(component, state, detail.take(500), System.currentTimeMillis())
        signals[component] = signal
        val message = "${component.name.lowercase()} state=${state.name.lowercase()} detail=${signal.detail}"
        when (state) {
            State.HEALTHY -> Log.i(TAG, message)
            State.DEGRADED -> Log.w(TAG, message)
            State.UNAVAILABLE, State.FAILED -> Log.e(TAG, message)
        }
    }

    fun snapshot(): List<Signal> = Component.values().mapNotNull(signals::get)

    fun get(component: Component): Signal? = signals[component]

    @androidx.annotation.VisibleForTesting
    fun resetForTest() {
        signals.clear()
    }

    private const val TAG = "JarvisHealth"
}
