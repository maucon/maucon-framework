package de.maucon.mauconframework.lifecycle

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.command.CommandGateway
import de.maucon.mauconframework.event.EventGateway
import de.maucon.mauconframework.lifecycle.test001.CommandHandlerComponent
import de.maucon.mauconframework.lifecycle.test001.Test001
import de.maucon.mauconframework.lifecycle.test001.TestCommand
import de.maucon.mauconframework.lifecycle.test001.TestEvent
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@DisplayName("Framework stop and reset")
class LifecycleTest {
    @Test
    fun test001() {
        Test001.eventCount = 0

        try {
            assertDoesNotThrow { MauConFramework.start(Test001::class.java) }

            assertTrue(CommandGateway.apply(TestCommand()).handled)
            EventGateway.publish(TestEvent())
            assertEquals(1, Test001.eventCount)

            val diagnostics = MauConFramework.diagnostics()
            val handlerDescriptor = diagnostics.commandHandlers.single {
                it.handlerClassType == CommandHandlerComponent::class.java &&
                        it.commandType == TestCommand::class.java
            }
            assertEquals("on", handlerDescriptor.handlerMethodName)
            assertEquals(Int.MAX_VALUE, handlerDescriptor.priority)
            assertTrue(diagnostics.eventSubscribers.any { it.eventType == TestEvent::class.java && it.isSync })

            MauConFramework.reset()

            assertTrue(MauConFramework.diagnostics().commandHandlers.none { it.commandType == TestCommand::class.java })
            assertTrue(MauConFramework.diagnostics().eventSubscribers.none { it.eventType == TestEvent::class.java })
            assertFalse(CommandGateway.apply(TestCommand()).handled)
            EventGateway.publish(TestEvent())
            assertEquals(1, Test001.eventCount)

            MauConFramework.clearCache()
            assertDoesNotThrow { MauConFramework.start(Test001::class.java) }

            assertTrue(CommandGateway.apply(TestCommand()).handled)
            EventGateway.publish(TestEvent())
            assertEquals(2, Test001.eventCount)
        } finally {
            MauConFramework.stop()
        }
    }

    @Test
    fun test002() {
        Test001.eventCount = 0

        try {
            assertDoesNotThrow { MauConFramework.start(Test001::class.java) }
            assertDoesNotThrow { MauConFramework.start(Test001::class.java) }

            val diagnostics = MauConFramework.diagnostics()
            assertEquals(2, diagnostics.commandHandlers.count { it.commandType == TestCommand::class.java })
            assertEquals(2, diagnostics.eventSubscribers.count { it.eventType == TestEvent::class.java })

            assertTrue(CommandGateway.apply(TestCommand()).handled)
            EventGateway.publish(TestEvent())
            assertEquals(2, Test001.eventCount)
        } finally {
            MauConFramework.stop()
        }
    }
}
