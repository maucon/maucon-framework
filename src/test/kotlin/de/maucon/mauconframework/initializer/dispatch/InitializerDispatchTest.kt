package de.maucon.mauconframework.initializer.dispatch

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.initializer.dispatch.test001.Test001
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Initializer command and event access")
class InitializerDispatchTest : FrameworkTest() {
    @Test
    fun initializerCanDispatchAndPublish() {
        assertDoesNotThrow { MauConFramework.start(Test001::class.java) }

        assertTrue(Test001.commandHandled)
        assertTrue(Test001.eventReceived)
    }
}
