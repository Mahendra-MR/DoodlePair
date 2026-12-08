package com.doodlepair.app.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsEventTest {

    private val allEvents: List<AnalyticsEvent> = listOf(
        AnalyticsEvent.PairingOptionSelected(PairMethod.Create),
        AnalyticsEvent.PairCodeShared,
        AnalyticsEvent.PairCodeRegenerated,
        AnalyticsEvent.PairJoined(PairMethod.Join),
        AnalyticsEvent.PairJoinFailed(PairMethod.Join, JoinFailureReason.PairFull),
        AnalyticsEvent.PairLeft,
        AnalyticsEvent.DrawingOpened(DrawSource.HomeScreenDoubleTap),
        AnalyticsEvent.FloatingPenStarted,
        AnalyticsEvent.FloatingPenStopped,
        AnalyticsEvent.DrawingSessionEnded(strokeCount = 3),
        AnalyticsEvent.StrokeSendFailed,
        AnalyticsEvent.ItemsErased(count = 2),
        AnalyticsEvent.UndoUsed(succeeded = true),
        AnalyticsEvent.TextNoteAdded(length = 12),
        AnalyticsEvent.PenColorSelected(colorIndex = 1),
        AnalyticsEvent.PenWidthSelected(widthIndex = 2),
        AnalyticsEvent.CanvasCleared(succeeded = false),
        AnalyticsEvent.DrawingSaved(succeeded = true),
        AnalyticsEvent.QuickReactionSent(reactionIndex = 0),
    )

    // Firebase rejects names that break these rules, silently dropping the event.
    private val validName = Regex("^[a-z][a-z0-9_]{0,39}$")

    @Test
    fun `event names follow Firebase naming rules`() {
        allEvents.forEach { assertTrue(it.name, validName.matches(it.name)) }
    }

    @Test
    fun `parameter names follow Firebase naming rules`() {
        allEvents.flatMap { it.params.keys }.forEach { assertTrue(it, validName.matches(it)) }
    }

    @Test
    fun `event names are unique`() {
        assertEquals(allEvents.size, allEvents.map { it.name }.toSet().size)
    }

    @Test
    fun `parameter values are types Firebase accepts`() {
        allEvents.flatMap { it.params.values }.forEach { value ->
            assertTrue("$value", value is String || value is Long || value is Double)
        }
    }

    @Test
    fun `a failed join reports how and why`() {
        val event = AnalyticsEvent.PairJoinFailed(PairMethod.Create, JoinFailureReason.Error)

        assertEquals(mapOf("method" to "create", "reason" to "error"), event.params)
    }

    @Test
    fun `draw sources round-trip through their stored value`() {
        DrawSource.entries.forEach { assertEquals(it, DrawSource.fromValue(it.value)) }
        assertEquals(DrawSource.PenButton, DrawSource.fromValue(null))
        assertEquals(DrawSource.PenButton, DrawSource.fromValue("unknown"))
    }

    @Test
    fun `user property names follow Firebase rules`() {
        val validProperty = Regex("^[a-z][a-z0-9_]{0,23}$")
        AnalyticsUserProperty.entries.forEach {
            assertTrue(it.propertyName, validProperty.matches(it.propertyName))
        }
    }
}
