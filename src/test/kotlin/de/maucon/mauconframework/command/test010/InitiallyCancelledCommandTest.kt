package de.maucon.mauconframework.command.test010

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.command.CommandGateway
import de.maucon.mauconframework.command.CommandHandler
import de.maucon.mauconframework.command.cancellable.CancellableCommand
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Initially cancelled command")
class InitiallyCancelledCommandTest : FrameworkTest() {
    @Test
    fun skipsIgnoreCancelledHandlersWhenAlreadyCancelled() {
        assertDoesNotThrow { MauConFramework.start(InitiallyCancelledCommandTest::class.java) }

        val command = TestCommand()
        CommandGateway.apply(command)

        assertEquals(listOf(1), command.order)
    }
}

@Injectable
class CommandHandler1 {
    @CommandHandler(priority = 1)
    fun on(command: TestCommand) {
        command.order.add(1)
    }
}

@Injectable
class CommandHandler2 {
    @CommandHandler(priority = 2, ignoreCancelled = true)
    fun on(command: TestCommand) {
        command.order.add(2)
    }
}

data class TestCommand(
    val order: MutableList<Int> = mutableListOf()
) : CancellableCommand() {
    init {
        cancel()
    }
}
