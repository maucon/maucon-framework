package de.maucon.mauconframework.edge_cases.bridge_methods.test001

import de.maucon.mauconframework.command.CommandHandler
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.event.EventSubscriber
import de.maucon.mauconframework.initializer.Initializer
import de.maucon.mauconframework.query.Query
import de.maucon.mauconframework.query.QueryHandler

object Test001 {
    var eventCount = 0
    var initializerCount = 0
}

interface CommandContract<T> {
    fun handle(command: T)
}

@Injectable
class GenericCommandHandler : CommandContract<TestCommand> {
    @CommandHandler
    override fun handle(command: TestCommand) {
        command.handled = true
    }
}

data class TestCommand(var handled: Boolean = false)

class UnrelatedCommand

interface EventContract<T> {
    fun on(event: T)
}

@Injectable
class GenericEventSubscriber : EventContract<TestEvent> {
    @EventSubscriber
    override fun on(event: TestEvent) {
        Test001.eventCount++
    }
}

class TestEvent

interface QueryContract<T> {
    fun handle(query: T): String
}

@Injectable
class GenericQueryHandler : QueryContract<TestQuery> {
    @QueryHandler
    override fun handle(query: TestQuery): String = query.value
}

data class TestQuery(val value: String = "ok") : Query<String>

interface InitializerContract<T> {
    fun initialize(value: T)
}

@Injectable
class GenericInitializer : InitializerContract<InitializerDependency> {
    @Initializer
    override fun initialize(value: InitializerDependency) {
        Test001.initializerCount++
    }
}

@Injectable
class InitializerDependency
