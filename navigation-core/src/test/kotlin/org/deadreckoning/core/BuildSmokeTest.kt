package org.deadreckoning.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class BuildSmokeTest {
    @Test
    fun scaffoldMarker() {
        assertEquals("Dead Reckoning: infrastructure smoke", BuildSmoke.MESSAGE)
    }
}
