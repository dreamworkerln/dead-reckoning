package org.deadreckoning.host

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.io.PrintStream

class MainTest {
    @Test
    fun reportsInvalidCommand() {
        val original = System.out
        val output = ByteArrayOutputStream()
        try {
            System.setOut(PrintStream(output))
            assertEquals(2, runCli(emptyList(), System.`in`, output))
        } finally {
            System.setOut(original)
        }
        assertEquals("", output.toString().trim())
    }
}
