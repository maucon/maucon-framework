package de.maucon.mauconframework.ordering.command.test001

import de.maucon.mauconframework.command.CommandHandler
import de.maucon.mauconframework.di.annotation.Injectable

class Test001

@Injectable
class Handler {
    @CommandHandler(priority = 1)
    fun b(command: TestCommand) {
        command.order.add(2)
    }

    @CommandHandler(priority = 1)
    fun a(command: TestCommand) {
        command.order.add(1)
    }
}

data class TestCommand(val order: MutableList<Int> = mutableListOf())
