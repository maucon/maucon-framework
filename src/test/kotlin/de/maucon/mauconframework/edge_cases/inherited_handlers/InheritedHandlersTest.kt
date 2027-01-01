package de.maucon.mauconframework.edge_cases.inherited_handlers

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.command.CommandGateway
import de.maucon.mauconframework.edge_cases.inherited_handlers.test001.Test001
import de.maucon.mauconframework.edge_cases.inherited_handlers.test001.TestCommand
import de.maucon.mauconframework.edge_cases.inherited_handlers.test001.TestEvent
import de.maucon.mauconframework.event.EventGateway
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Inherited command and event handlers")
class InheritedHandlersTest : FrameworkTest() {
    @Test
    fun discoversPublicHandlersFromSuperclasses() {
        Test001.eventReceived = false
        assertDoesNotThrow { MauConFramework.start(Test001::class.java) }

        val command = CommandGateway.apply(TestCommand())
        EventGateway.publish(TestEvent())

        assertTrue(command.handledByBase)
        assertTrue(Test001.eventReceived)
    }
}
