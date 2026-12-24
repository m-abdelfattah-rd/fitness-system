package com.mohammad.sport.ui

import com.mohammad.sport.data.repo.FastProtocolUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FastStartPlanTest {
    private val protocols = listOf(
        FastProtocolUi(1L, "16:8", 16.0, 8.0, "20:00", true),
        FastProtocolUi(2L, "18:6", 18.0, 6.0, "20:00", true)
    )

    @Test fun selectedProtocolWinsOverHourChips() {
        val plan = resolveFastStart(protocols, selectedProtocolId = 2L, selectedHours = 14)
        assertEquals(2L, plan.protocolId)
        assertEquals(18, plan.fastHours)
    }

    @Test fun noProtocolFallsBackToHoursWithNullId() {
        val plan = resolveFastStart(emptyList(), selectedProtocolId = null, selectedHours = 16)
        assertNull(plan.protocolId)
        assertEquals(16, plan.fastHours)
    }

    @Test fun staleProtocolIdFallsBackInsteadOfCrashing() {
        val plan = resolveFastStart(protocols, selectedProtocolId = 99L, selectedHours = 14)
        assertNull(plan.protocolId)
        assertEquals(14, plan.fastHours)
    }

    @Test fun warningNamesContraindications() {
        assertTrue(FASTING_CONTRAINDICATION_AR.contains("الحمل"))
        assertTrue(FASTING_CONTRAINDICATION_AR.contains("الإنسولين"))
        assertTrue(FASTING_CONTRAINDICATION_AR.contains("طبيبك"))
    }
}
