package de.maucon.mauconframework.initializer.dispatch

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.initializer.dispatch.test001.Test001
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import kotlin.test.assertTrue

@DisplayName("Initializer command and event access")
class InitializerDispatchTest {
    @Test
    fun test001() {
        try {
            assertDoesNotThrow { MauConFramework.start(Test001::class.java) }

            assertTrue(Test001.commandHandled)
            assertTrue(Test001.eventReceived)
        } finally {
            MauConFramework.stop()
        }
    }
}
