package de.maucon.mauconframework.edge_cases.bridge_methods

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.command.CommandGateway
import de.maucon.mauconframework.edge_cases.bridge_methods.test001.GenericCommandHandler
import de.maucon.mauconframework.edge_cases.bridge_methods.test001.GenericEventSubscriber
import de.maucon.mauconframework.edge_cases.bridge_methods.test001.GenericInitializer
import de.maucon.mauconframework.edge_cases.bridge_methods.test001.GenericQueryHandler
import de.maucon.mauconframework.edge_cases.bridge_methods.test001.InitializerDependency
import de.maucon.mauconframework.edge_cases.bridge_methods.test001.Test001
import de.maucon.mauconframework.edge_cases.bridge_methods.test001.TestCommand
import de.maucon.mauconframework.edge_cases.bridge_methods.test001.TestEvent
import de.maucon.mauconframework.edge_cases.bridge_methods.test001.TestQuery
import de.maucon.mauconframework.edge_cases.bridge_methods.test001.UnrelatedCommand
import de.maucon.mauconframework.event.EventGateway
import de.maucon.mauconframework.query.QueryGateway
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Generated bridge methods are ignored during discovery")
class BridgeMethodDiscoveryTest : FrameworkTest() {
    @Test
    fun registersOnlyTheRealCommandHandlerMethod() {
        MauConFramework.start(listOf(GenericCommandHandler::class.java))

        assertEquals(1, MauConFramework.diagnostics().commandHandlers.size)
        assertTrue(CommandGateway.apply(TestCommand()).handled)
        assertDoesNotThrow { CommandGateway.apply(UnrelatedCommand()) }
    }

    @Test
    fun registersOnlyTheRealEventSubscriberMethod() {
        Test001.eventCount = 0
        MauConFramework.start(listOf(GenericEventSubscriber::class.java))

        EventGateway.publish(TestEvent())

        assertEquals(1, Test001.eventCount)
        assertEquals(1, MauConFramework.diagnostics().eventSubscribers.size)
    }

    @Test
    fun registersOnlyTheRealQueryHandlerMethod() {
        assertDoesNotThrow { MauConFramework.start(listOf(GenericQueryHandler::class.java)) }

        assertEquals("ok", QueryGateway.query(TestQuery()))
        assertEquals(1, MauConFramework.diagnostics().queryHandlers.size)
    }

    @Test
    fun registersOnlyTheRealInitializerMethod() {
        Test001.initializerCount = 0
        assertDoesNotThrow {
            MauConFramework.start(
                listOf(GenericInitializer::class.java, InitializerDependency::class.java)
            )
        }

        assertEquals(1, Test001.initializerCount)
    }
}
