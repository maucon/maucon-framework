package de.maucon.mauconframework.ordering.command

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.command.CommandGateway
import de.maucon.mauconframework.ordering.command.test001.Test001
import de.maucon.mauconframework.ordering.command.test001.TestCommand
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Deterministic command handler ordering")
class CommandOrderingTest : FrameworkTest() {
    @Test
    fun ordersEqualPriorityHandlersByMethodName() {
        assertDoesNotThrow { MauConFramework.start(Test001::class.java) }

        val command = CommandGateway.apply(TestCommand())
        assertEquals(listOf(1, 2), command.order)
    }
}
