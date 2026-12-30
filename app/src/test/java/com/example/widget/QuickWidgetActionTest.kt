package com.example.widget

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Traducción y espera de las acciones del widget rápido, sin Android ni Glance. */
class QuickWidgetActionTest {

    @Test
    fun `known widget keys map to their action`() {
        assertEquals(QuickWidgetAction.TASK_LIST, QuickWidgetAction.fromKey("task_list"))
        assertEquals(QuickWidgetAction.AUDIO, QuickWidgetAction.fromKey("audio"))
        assertEquals(QuickWidgetAction.DRAWING, QuickWidgetAction.fromKey("drawing"))
        assertEquals(QuickWidgetAction.CAMERA, QuickWidgetAction.fromKey("camera"))
    }

    @Test
    fun `unknown or missing key is ignored`() {
        assertNull(QuickWidgetAction.fromKey("unknown"))
        assertNull(QuickWidgetAction.fromKey(null))

        val pendiente = QuickWidgetPending()
        assertEquals(QuickWidgetDecision.Ignorar, decidirAccionWidget("unknown", true, pendiente))
        assertEquals(QuickWidgetDecision.Ignorar, decidirAccionWidget(null, false, pendiente))
        assertNull(pendiente.drena())
    }

    @Test
    fun `unlocked vault executes immediately without storing a pending action`() {
        val pendiente = QuickWidgetPending()
        val decision = decidirAccionWidget("audio", true, pendiente)

        assertEquals(QuickWidgetDecision.Ejecutar(QuickWidgetAction.AUDIO), decision)
        assertNull(pendiente.drena())
    }

    @Test
    fun `locked vault stores the action and keeps the last one until drained`() {
        val pendiente = QuickWidgetPending()

        assertEquals(
            QuickWidgetDecision.Pendiente(QuickWidgetAction.TASK_LIST),
            decidirAccionWidget("task_list", false, pendiente)
        )
        assertEquals(
            QuickWidgetDecision.Pendiente(QuickWidgetAction.CAMERA),
            decidirAccionWidget("camera", false, pendiente)
        )

        assertEquals(QuickWidgetAction.CAMERA, pendiente.drena())
        assertNull(pendiente.drena())
    }

    @Test
    fun `each action has a distinct non-empty key`() {
        val keys = QuickWidgetAction.entries.map { it.key }
        assertTrue(keys.all { it.isNotBlank() })
        assertEquals(keys.size, keys.toSet().size)
    }
}
