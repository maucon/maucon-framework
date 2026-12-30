package de.maucon.mauconframework.lifecycle.failed_start.test001

import de.maucon.mauconframework.command.CommandHandler
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.event.EventSubscriber
import de.maucon.mauconframework.initializer.Initializer

object Test001 {
    var eventCount = 0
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
}

@Injectable
class FailingInitializer {
    @Initializer
    fun init() {
        throw IllegalStateException("initializer failed")
    }
}

data class TestCommand(var handled: Boolean = false)

class TestEvent
