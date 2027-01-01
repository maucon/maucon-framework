package de.maucon.mauconframework.command.test002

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

@DisplayName("Multiple command handlers")
object MultipleCommandHandlersTest : FrameworkTest() {
    @Test
    fun invokesEveryMatchingHandler() {
        val components = assertDoesNotThrow { MauConFramework.start(MultipleCommandHandlersTest::class.java) }
        val componentClasses = components.map { it.javaClass }
        assertContains<Class<*>>(componentClasses, CommandHandler1::class.java)
        assertContains<Class<*>>(componentClasses, CommandHandler2::class.java)
        assertContains<Class<*>>(componentClasses, CommandHandler3::class.java)

        val cmd = CommandGateway.apply(TestCommand())

        assertEquals(3, cmd.count)
    }
}

@Injectable
class CommandHandler1 {
    @CommandHandler
    fun on(command: TestCommand) {
        command.count++
    }
}

@Injectable
class CommandHandler2 {
    @CommandHandler
    fun on(command: TestCommand) {
        command.count++
    }
}

@Injectable
class CommandHandler3 {
    @CommandHandler
    fun on(command: TestCommand) {
        command.count++
    }
}

data class TestCommand(
    var count: Int = 0
)
