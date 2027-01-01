package de.maucon.mauconframework.initializer.dispatch.test001

import de.maucon.mauconframework.command.CommandGateway
import de.maucon.mauconframework.command.CommandHandler
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.event.EventGateway
import de.maucon.mauconframework.event.EventSubscriber
import de.maucon.mauconframework.initializer.Initializer

object Test001 {
    var commandHandled = false
    var eventReceived = false
}

@Injectable
class InitializingComponent {
    @Initializer
    fun init() {
        Test001.commandHandled = CommandGateway.apply(TestCommand()).handled
        EventGateway.publish(TestEvent())
    }
}

@Injectable
class CommandHandlerComponent {
    @CommandHandler
    fun on(command: TestCommand) {
        command.handled = true
    }
}

@Injectable
class EventListenerComponent {
    @EventSubscriber(sync = true)
    fun on(event: TestEvent) {
        Test001.eventReceived = true
    }
}

data class TestCommand(var handled: Boolean = false)

class TestEvent
