package de.maucon.mauconframework.edge_cases.annotation_discovery

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.command.CommandGateway
import de.maucon.mauconframework.edge_cases.annotation_discovery.test001.Product
import de.maucon.mauconframework.edge_cases.annotation_discovery.test001.Test001
import de.maucon.mauconframework.edge_cases.annotation_discovery.test001.TestCommand
import de.maucon.mauconframework.edge_cases.annotation_discovery.test001.TestEvent
import de.maucon.mauconframework.event.EventGateway
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Annotation discovery gaps")
class AnnotationDiscoveryGapTest : FrameworkTest() {
    @Test
    fun ignoresPrivateMethodsAndFactoryMethodsOutsideConfiguration() {
        Test001.privateCommandCalled = false
        Test001.privateEventReceived = false
        Test001.privateInitializerCalled = false

        val components = assertDoesNotThrow { MauConFramework.start(Test001::class.java) }

        val command = CommandGateway.apply(TestCommand())
        EventGateway.publish(TestEvent())

        assertEquals(1, command.publicInvocations)
        assertFalse(Test001.privateCommandCalled)
        assertFalse(Test001.privateEventReceived)
        assertFalse(Test001.privateInitializerCalled)
        assertTrue(components.none { it is Product })
    }
}
