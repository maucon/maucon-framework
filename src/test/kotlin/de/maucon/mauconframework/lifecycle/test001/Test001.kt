package de.maucon.mauconframework.lifecycle.test001

import de.maucon.mauconframework.command.CommandHandler
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.event.EventSubscriber
import java.util.concurrent.atomic.AtomicInteger

object Test001 {
    var eventCount = 0
    val asyncEventCount = AtomicInteger(0)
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
    @EventSubscriber
    fun on(event: TestEvent) {
        Test001.eventCount++
    }

    @EventSubscriber(async = true)
    fun onAsync(event: TestEvent) {
        Test001.asyncEventCount.incrementAndGet()
    }
}

data class TestCommand(var handled: Boolean = false)

class TestEvent
