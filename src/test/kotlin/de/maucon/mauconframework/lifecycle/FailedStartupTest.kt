package de.maucon.mauconframework.lifecycle

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.command.CommandGateway
import de.maucon.mauconframework.event.EventGateway
import de.maucon.mauconframework.initializer.exception.InitializeMethodInvocationException
import de.maucon.mauconframework.lifecycle.failed_start.test001.Test001
import de.maucon.mauconframework.lifecycle.failed_start.test001.TestCommand
import de.maucon.mauconframework.lifecycle.failed_start.test001.TestEvent
import de.maucon.mauconframework.lifecycle.test001.Test001 as StableTest
import de.maucon.mauconframework.lifecycle.test001.TestCommand as StableCommand
import de.maucon.mauconframework.lifecycle.test001.TestEvent as StableEvent
import de.maucon.mauconframework.testutil.FrameworkTest
import de.maucon.mauconframework.testutil.awaitCondition
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows

@DisplayName("Failed startup cleanup")
class FailedStartupTest : FrameworkTest() {
    @Test
    fun failedStartupRestoresPreviousRegistrations() {
        Test001.eventCount = 0
        StableTest.eventCount = 0
        StableTest.asyncEventCount.set(0)

        assertDoesNotThrow { MauConFramework.start(StableTest::class.java) }

        assertTrue(CommandGateway.apply(StableCommand()).handled)
        EventGateway.publish(StableEvent())
        awaitCondition(description = "stable event delivery") {
            StableTest.eventCount == 1 && StableTest.asyncEventCount.get() == 1
        }

        val exception = assertThrows<InitializeMethodInvocationException> {
            MauConFramework.start(Test001::class.java)
        }
        assertEquals(IllegalStateException::class, exception.cause!!::class)

        assertFalse(CommandGateway.apply(TestCommand()).handled)
        EventGateway.publish(TestEvent())
        assertEquals(0, Test001.eventCount)

        assertTrue(MauConFramework.diagnostics().commandHandlers.none { it.commandType == TestCommand::class.java })
        assertTrue(MauConFramework.diagnostics().eventSubscribers.none { it.eventType == TestEvent::class.java })

        assertTrue(CommandGateway.apply(StableCommand()).handled)
        EventGateway.publish(StableEvent())
        awaitCondition(description = "stable event delivery after failed startup") {
            StableTest.eventCount == 2 && StableTest.asyncEventCount.get() == 2
        }
    }
}
