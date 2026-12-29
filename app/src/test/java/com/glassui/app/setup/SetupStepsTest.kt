package com.glassui.app.setup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SetupStepsTest {
    private val required = SetupStep.entries.filter { it.required }.toSet()

    @Test
    fun startsWithAccessibility() = assertEquals(SetupStep.ACCESSIBILITY, nextStep(emptySet()))

    @Test
    fun revokedPermissionComesBack() =
        assertEquals(SetupStep.NOTIFICATIONS, nextStep(SetupStep.entries.toSet() - SetupStep.NOTIFICATIONS))

    @Test
    fun optionalStepsNeverBlock() = assertNull(nextStep(required))
}
