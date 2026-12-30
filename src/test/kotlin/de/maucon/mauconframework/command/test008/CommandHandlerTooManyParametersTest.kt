package de.maucon.mauconframework.command.test008

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.command.CommandHandler
import de.maucon.mauconframework.command.exception.InvalidCommandHandlerParameterSizeException
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertContains
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("Command handler with multiple parameters")
object CommandHandlerTooManyParametersTest : FrameworkTest() {
    @Test
    fun failsForHandlerWithMultipleParameters() {
        val exception = assertThrows<InvalidCommandHandlerParameterSizeException> { MauConFramework.start(CommandHandlerTooManyParametersTest::class.java) }
        assertContains(exception.message!!, "Command handler")
    }
}

@Injectable
class CommandHandler1 {
    @CommandHandler
    fun on(a: Int, b: String) {
    }
}
