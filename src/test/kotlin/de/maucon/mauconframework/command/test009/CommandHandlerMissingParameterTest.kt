package de.maucon.mauconframework.command.test009

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.command.CommandHandler
import de.maucon.mauconframework.command.exception.InvalidCommandHandlerParameterSizeException
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertContains
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("Command handler without parameters")
object CommandHandlerMissingParameterTest : FrameworkTest() {
    @Test
    fun failsForHandlerWithoutParameters() {
        val exception = assertThrows<InvalidCommandHandlerParameterSizeException> {
            MauConFramework.start(CommandHandlerMissingParameterTest::class.java)
        }

        assertContains(exception.message!!, "Command handler")
    }
}

@Injectable
class CommandHandler1 {
    @CommandHandler
    fun on() {
    }
}
