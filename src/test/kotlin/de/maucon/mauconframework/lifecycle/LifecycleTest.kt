package de.maucon.mauconframework.lifecycle

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.command.CommandGateway
import de.maucon.mauconframework.event.EventGateway
import de.maucon.mauconframework.lifecycle.test001.CommandHandlerComponent
import de.maucon.mauconframework.lifecycle.test001.Test001
import de.maucon.mauconframework.lifecycle.test001.TestCommand
import de.maucon.mauconframework.lifecycle.test001.TestEvent
import de.maucon.mauconframework.testutil.FrameworkTest
import de.maucon.mauconframework.testutil.awaitCondition
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Framework stop")
class LifecycleTest : FrameworkTest() {
    @Test
    fun stopClearsRegistrationsAndAllowsRestart() {
        Test001.eventCount = 0
        Test001.asyncEventCount.set(0)
        assertDoesNotThrow { MauConFramework.start(Test001::class.java) }

        assertTrue(CommandGateway.apply(TestCommand()).handled)
        EventGateway.publish(TestEvent())
        awaitCondition(description = "initial event delivery") {
            Test001.eventCount == 1 && Test001.asyncEventCount.get() == 1
        }

        val diagnostics = MauConFramework.diagnostics()
        val handlerDescriptor = diagnostics.commandHandlers.single {
            it.handlerClassType == CommandHandlerComponent::class.java &&
                    it.commandType == TestCommand::class.java
        }
        assertEquals("on", handlerDescriptor.handlerMethodName)
        assertEquals(Int.MAX_VALUE, handlerDescriptor.priority)
        assertTrue(diagnostics.eventSubscribers.any { it.eventType == TestEvent::class.java && it.isSync })

        MauConFramework.stop()

        val afterReset = MauConFramework.diagnostics()
        assertTrue(afterReset.commandHandlers.isEmpty())
        assertTrue(afterReset.eventSubscribers.isEmpty())
        assertFalse(CommandGateway.apply(TestCommand()).handled)
        EventGateway.publish(TestEvent())
        assertEquals(1, Test001.eventCount)

        MauConFramework.clearCache()
        assertDoesNotThrow { MauConFramework.start(Test001::class.java) }

        assertTrue(CommandGateway.apply(TestCommand()).handled)
        EventGateway.publish(TestEvent())
        awaitCondition(description = "event delivery after restart") {
            Test001.eventCount == 2 && Test001.asyncEventCount.get() == 2
        }
    }

    @Test
    fun duplicateStartsAccumulateAndAreReported() {
        Test001.eventCount = 0
        Test001.asyncEventCount.set(0)
        assertDoesNotThrow { MauConFramework.start(Test001::class.java) }
        assertDoesNotThrow { MauConFramework.start(Test001::class.java) }

        val diagnostics = MauConFramework.diagnostics()
        assertEquals(2, diagnostics.commandHandlers.count { it.commandType == TestCommand::class.java })
        assertEquals(4, diagnostics.eventSubscribers.count { it.eventType == TestEvent::class.java })

        assertTrue(CommandGateway.apply(TestCommand()).handled)
        EventGateway.publish(TestEvent())
        awaitCondition(description = "duplicate event delivery") {
            Test001.eventCount == 2 && Test001.asyncEventCount.get() == 2
        }
    }
}
