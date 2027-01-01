package de.maucon.mauconframework.runtime_scope.test001

import de.maucon.mauconframework.command.CommandHandler
import de.maucon.mauconframework.di.Provider
import de.maucon.mauconframework.di.annotation.Configuration
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.event.EventSubscriber
import de.maucon.mauconframework.initializer.Initializer

class Test001

open class Server(open val name: String)

@Injectable
class ServerConsumer(val server: Provider<Server>) {
    fun current(): String = server.get().name
}

class ServerHolder(val server: Provider<Server>)

@Configuration
class ServerProviderConfig {
    @Injectable
    fun server(): Server = Server("component")

    @Injectable
    fun holder(server: Provider<Server>): ServerHolder = ServerHolder(server)
}

@Injectable
class ProviderInitializer {
    lateinit var server: Provider<Server>

    @Initializer
    fun capture(server: Provider<Server>) {
        this.server = server
    }

    fun current(): String = server.get().name
}

class TestCommand(var handled: Boolean = false)

class TestEvent

@Injectable
class LifecycleComponent {
    var initialized = false
    var eventCount = 0

    @Initializer
    fun initialize() {
        initialized = true
    }

    @CommandHandler
    fun on(command: TestCommand) {
        command.handled = true
    }

    @EventSubscriber(sync = true)
    fun on(event: TestEvent) {
        eventCount++
    }
}
