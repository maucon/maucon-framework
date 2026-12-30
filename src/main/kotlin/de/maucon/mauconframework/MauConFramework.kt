package de.maucon.mauconframework

import de.maucon.mauconframework.command.CommandBus
import de.maucon.mauconframework.command.CommandHandler
import de.maucon.mauconframework.command.service.CommandService
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.di.service.DependencyInjector
import de.maucon.mauconframework.event.EventBus
import de.maucon.mauconframework.event.EventSubscriber
import de.maucon.mauconframework.event.service.EventService
import de.maucon.mauconframework.initializer.Initializer
import de.maucon.mauconframework.initializer.service.InitializerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.slf4j.LoggerFactory

/**
 * Entry point for initializing the dependency injection framework.
 *
 * This object scans packages for injectable components, instantiates them,
 * injects dependencies, runs initializers, and registers event subscribers and
 * command handlers. Each [start] call creates an isolated
 * [MauConFrameworkContext] that owns its handlers, subscribers, and event
 * coroutine scope.
 *
 * ### Usage
 * ```kotlin
 * MauConFramework.start(MyApplication::class.java).use { framework ->
 *     framework.dispatch(MyCommand())
 *     framework.publish(MyEvent())
 * }
 * ```
 *
 * @see Injectable
 * @see EventSubscriber
 * @see CommandHandler
 * @see Initializer
 * @see MauConFrameworkContext
 */
object MauConFramework {
    private val log = LoggerFactory.getLogger(MauConFramework::class.java)

    /**
     * Initializes the framework starting from the package of [baseClass].
     *
     * This function performs the following steps:
     * 1. Scans the package of [baseClass] and all subpackages for classes annotated with [Injectable].
     * 2. Instantiates each component and resolves its dependencies.
     * 3. Executes any component initializers defined in the system.
     * 4. Registers event subscribers and command handlers found among the components.
     *
     * The returned context owns the initialized components and all registrations.
     * Close it when the framework is no longer needed so that pending event
     * subscribers are cancelled and registrations are released.
     *
     * @param baseClass The root class whose package hierarchy will be scanned
     *                  for injectable components.
     * @return The started framework context.
     *
     * @see Injectable
     * @see EventSubscriber
     * @see CommandHandler
     * @see Initializer
     * @see MauConFrameworkContext
     */
    fun start(baseClass: Class<*>): MauConFrameworkContext {
        val components = DependencyInjector.instantiateClasses(baseClass)
        val commandBus = CommandBus()
        val eventBus = EventBus()
        val eventScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        try {
            InitializerService.runInitializers(components)
            EventService.registerEvents(eventBus, components)
            CommandService.registerCommands(commandBus, components)
        } catch (e: Throwable) {
            eventScope.cancel()
            commandBus.clear()
            eventBus.clear()
            throw e
        }

        log.info("Started ${baseClass.simpleName}!")
        return MauConFrameworkContext(
            components = components.values.toList(),
            commandBus = commandBus,
            eventBus = eventBus,
            eventScope = eventScope
        )
    }
}
