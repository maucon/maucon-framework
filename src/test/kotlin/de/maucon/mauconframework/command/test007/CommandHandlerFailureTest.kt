package de.maucon.mauconframework.command.test007

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.command.CommandGateway
import de.maucon.mauconframework.command.CommandHandler
import de.maucon.mauconframework.command.exception.CommandExecutionException
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertContains
import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows

@DisplayName("Command handler failure")
object CommandHandlerFailureTest : FrameworkTest() {
    @Test
    fun wrapsHandlerFailureAndStopsRemainingHandlers() {
        val components = assertDoesNotThrow { MauConFramework.start(CommandHandlerFailureTest::class.java) }
        val componentClasses = components.map { it.javaClass }
        assertContains<Class<*>>(componentClasses, CommandHandler1::class.java)
        assertContains<Class<*>>(componentClasses, CommandHandler2::class.java)

        val command = TestCommand()
        val exception = assertThrows<CommandExecutionException> { CommandGateway.apply(command) }
        assertEquals(RuntimeException::class, exception.cause!!::class)
        assertEquals(1, command.count)
    }
}

@Injectable
class CommandHandler1 {
    @CommandHandler(priority = 1)
    fun on(command: TestCommand) {
        command.count++

        throw RuntimeException("CommandHandler1 throwing exception")
    }
}

@Injectable
class CommandHandler2 {
    @CommandHandler(priority = 2)
    fun on(command: TestCommand) {
        command.count++
    }
}

open class TestCommand(
    var count: Int = 0,
)
