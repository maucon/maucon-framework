package de.maucon.mauconframework.context.test001

import de.maucon.mauconframework.command.CommandHandler
import de.maucon.mauconframework.di.annotation.Injectable

class Test001

@Injectable
class CommandHandler1 {
    @CommandHandler
    fun on(command: TestCommand) {
        command.count++
    }
}

data class TestCommand(var count: Int = 0)
