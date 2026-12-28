package org.deadreckoning.host

import org.deadreckoning.core.BuildSmoke
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.io.PrintStream

class MainTest {
    @Test
    fun printsCoreMarker() {
        val original = System.out
        val output = ByteArrayOutputStream()
        try {
            System.setOut(PrintStream(output))
            main()
        } finally {
            System.setOut(original)
        }
        assertEquals(BuildSmoke.MESSAGE, output.toString().trim())
    }
}
