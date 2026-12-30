package de.maucon.mauconframework.command.test001

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.command.CommandGateway
import de.maucon.mauconframework.command.CommandHandler
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertContains
import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Single command handler")
object SingleCommandHandlerTest : FrameworkTest() {
    @Test
    fun dispatchesCommandToHandler() {
        val components = assertDoesNotThrow { MauConFramework.start(SingleCommandHandlerTest::class.java) }
        val componentClasses = components.map { it.javaClass }
        assertContains<Class<*>>(componentClasses, CommandHandler1::class.java)

        val cmd = CommandGateway.apply(TestCommand("test"))

        assertEquals("CommandHandler1", cmd.name)
        assertEquals(1, cmd.count)
    }
}

@Injectable
class CommandHandler1 {
    @CommandHandler
    fun on(command: TestCommand) {

        command.count++
        command.name = "CommandHandler1"
    }
}

data class TestCommand(
    var name: String,
    var count: Int = 0
)
