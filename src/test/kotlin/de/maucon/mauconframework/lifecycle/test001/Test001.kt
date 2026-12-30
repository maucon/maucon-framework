package de.maucon.mauconframework.lifecycle.test001

import de.maucon.mauconframework.command.CommandHandler
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.event.EventSubscriber

object Test001 {
    var eventCount = 0
    var asyncEventCount = 0
}

@Injectable
class CommandHandlerComponent {
    @CommandHandler
    fun on(command: TestCommand) {
        command.handled = true
    }
}

@Injectable
class EventSubscriberComponent {
    @EventSubscriber(sync = true)
    fun on(event: TestEvent) {
        Test001.eventCount++
    }

    @EventSubscriber
    fun onAsync(event: TestEvent) {
        Test001.asyncEventCount++
    }
}

data class TestCommand(var handled: Boolean = false)

class TestEvent
