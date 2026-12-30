package de.maucon.mauconframework.edge_cases.inherited_handlers.test001

import de.maucon.mauconframework.command.CommandHandler
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.event.EventSubscriber

object Test001 {
    var eventReceived = false
}

abstract class BaseHandler {
    @CommandHandler
    fun onCommand(command: TestCommand) {
        command.handledByBase = true
    }

    @EventSubscriber(sync = true)
    fun onEvent(event: TestEvent) {
        Test001.eventReceived = true
    }
}

@Injectable
class ConcreteHandler : BaseHandler()

data class TestCommand(var handledByBase: Boolean = false)

class TestEvent
