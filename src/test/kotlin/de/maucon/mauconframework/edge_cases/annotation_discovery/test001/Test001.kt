package de.maucon.mauconframework.edge_cases.annotation_discovery.test001

import de.maucon.mauconframework.command.CommandHandler
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.event.EventSubscriber
import de.maucon.mauconframework.initializer.Initializer

object Test001 {
    var privateCommandCalled = false
    var privateEventReceived = false
    var privateInitializerCalled = false
}

@Injectable
class Component {
    @CommandHandler
    private fun privateCommand(command: TestCommand) {
        Test001.privateCommandCalled = true
    }

    @CommandHandler
    fun publicCommand(command: TestCommand) {
        command.publicInvocations++
    }

    @EventSubscriber
    private fun privateEvent(event: TestEvent) {
        Test001.privateEventReceived = true
    }

    @Initializer
    private fun privateInitializer() {
        Test001.privateInitializerCalled = true
    }
}

@Injectable
class NotAConfiguration {
    @Injectable
    fun ignoredProduct(): Product = Product()
}

class Product

data class TestCommand(var publicInvocations: Int = 0)

class TestEvent
