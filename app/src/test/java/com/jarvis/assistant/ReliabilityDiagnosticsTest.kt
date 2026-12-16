package com.jarvis.assistant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReliabilityDiagnosticsTest {
    @Before
    fun setUp() {
        ReliabilityDiagnostics.resetForTest()
    }

    @Test
    fun accessibilityAndGestureFailuresRemainSeparate() {
        ReliabilityDiagnostics.record(
            ReliabilityDiagnostics.Component.ACCESSIBILITY,
            ReliabilityDiagnostics.State.UNAVAILABLE,
            "service disconnected",
        )
        ReliabilityDiagnostics.record(
            ReliabilityDiagnostics.Component.GESTURE,
            ReliabilityDiagnostics.State.FAILED,
            "gesture callback timed out",
        )

        assertEquals(
            ReliabilityDiagnostics.State.UNAVAILABLE,
            ReliabilityDiagnostics.get(ReliabilityDiagnostics.Component.ACCESSIBILITY)?.state,
        )
        assertEquals(
            ReliabilityDiagnostics.State.FAILED,
            ReliabilityDiagnostics.get(ReliabilityDiagnostics.Component.GESTURE)?.state,
        )
        assertNotEquals(
            ReliabilityDiagnostics.get(ReliabilityDiagnostics.Component.ACCESSIBILITY)?.state,
            ReliabilityDiagnostics.get(ReliabilityDiagnostics.Component.GESTURE)?.state,
        )
    }

    @Test
    fun modelStatusDoesNotOverwriteAccessibilityStatus() {
        ReliabilityDiagnostics.record(
            ReliabilityDiagnostics.Component.ACCESSIBILITY,
            ReliabilityDiagnostics.State.HEALTHY,
            "service connected",
        )
        ReliabilityDiagnostics.record(
            ReliabilityDiagnostics.Component.MODEL,
            ReliabilityDiagnostics.State.FAILED,
            "provider request failed",
        )

        assertEquals(
            ReliabilityDiagnostics.State.HEALTHY,
            ReliabilityDiagnostics.get(ReliabilityDiagnostics.Component.ACCESSIBILITY)?.state,
        )
        assertEquals(
            ReliabilityDiagnostics.State.FAILED,
            ReliabilityDiagnostics.get(ReliabilityDiagnostics.Component.MODEL)?.state,
        )
        assertEquals(2, ReliabilityDiagnostics.snapshot().size)
    }
}
