package de.maucon.mauconframework

import de.maucon.mauconframework.command.CommandBus
import de.maucon.mauconframework.command.CommandHandler
import de.maucon.mauconframework.command.service.CommandService
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.di.data.ComponentDefinition
import de.maucon.mauconframework.di.exception.MauConFrameworkException
import de.maucon.mauconframework.di.service.DependencyInjector
import de.maucon.mauconframework.event.EventBus
import de.maucon.mauconframework.event.EventGateway
import de.maucon.mauconframework.event.EventSubscriber
import de.maucon.mauconframework.event.service.EventService
import de.maucon.mauconframework.initializer.Initializer
import de.maucon.mauconframework.initializer.service.InitializerService
import org.slf4j.LoggerFactory

/**
 * Entry point for initializing and managing the dependency injection framework.
 *
 * This object serves as the core of the DI framework. It is responsible for:
 * - Scanning packages for injectable components
 * - Instantiating component classes annotated with [Injectable]
 * - Injecting dependencies into component constructors
 * - Registering event subscribers ([EventSubscriber]) and command handlers ([CommandHandler])
 * - Executing component initializers ([Initializer])
 *
 * The framework keeps process-wide registrations. Call [stop] or [reset] to
 * clear command handlers, event subscribers, and the default event scope before
 * starting again. Scan metadata is cached separately and can be cleared with
 * [clearCache].
 *
 * ### Failure handling
 * Framework failures are reported as [MauConFrameworkException] subclasses.
 * Command handler failures are wrapped in `CommandExecutionException`, and
 * initializer failures in `InitializeMethodInvocationException`, both with the
 * original cause. Event subscriber runtime failures are logged and do not
 * propagate to the publisher.
 *
 * ### Usage
 * ```kotlin
 * val components = MauConFramework.start(MyApplication::class.java)
 * // ...
 * MauConFramework.stop()
 * ```
 *
 * @see Injectable
 * @see EventSubscriber
 * @see CommandHandler
 * @see Initializer
 */
object MauConFramework {
    private val log = LoggerFactory.getLogger(MauConFramework::class.java)

    /**
     * Initializes the dependency injection framework starting from the package
     * of the given [baseClass].
     *
     * This function performs the following steps:
     * 1. Scans the package of [baseClass] and all subpackages for classes annotated with [Injectable].
     * 2. Instantiates each component and resolves its dependencies.
     * 3. Registers event subscribers and command handlers found among the components.
     * 4. Executes component initializers, allowing them to dispatch commands and publish events.
     *
     * If startup fails, registrations added by this call are removed before the
     * failure is rethrown.
     *
     * @param baseClass The root class whose package hierarchy will be scanned
     *                  for injectable components.
     * @return A collection of fully initialized component instances.
     *
     * @see Injectable
     * @see EventSubscriber
     * @see CommandHandler
     * @see Initializer
     */
    fun start(baseClass: Class<*>): Collection<Any> =
        startComponents(
            components = DependencyInjector.instantiateClasses(baseClass),
            sourceName = baseClass.simpleName
        )

    /**
     * Initializes the framework using an explicit list of component classes
     * instead of scanning a package.
     *
     * The classes are classified by their annotations: `@Injectable` and
     * `@Configuration` classes are processed, and factory methods on
     * `@Configuration` classes are registered. Classes marked with neither
     * annotation are ignored.
     *
     * @param componentClasses The component and configuration classes to
     *                         instantiate.
     * @return A collection of fully initialized component instances.
     */
    fun start(componentClasses: Collection<Class<*>>): Collection<Any> =
        startComponents(
            components = DependencyInjector.instantiateClasses(componentClasses),
            sourceName = "explicit component list"
        )

    private fun startComponents(
        components: Map<ComponentDefinition, Any>,
        sourceName: String
    ): Collection<Any> {
        val handlerSnapshot = CommandBus.snapshot()
        val subscriberSnapshot = EventBus.snapshot()

        try {
            EventService.registerEvents(components)
            CommandService.registerCommands(components)
            InitializerService.runInitializers(components)
        } catch (e: Exception) {
            CommandBus.restore(handlerSnapshot)
            EventBus.restore(subscriberSnapshot)

            if (e is MauConFrameworkException) throw e
            throw MauConFrameworkException("Framework startup failed: ${e.message}", e)
        } catch (e: Throwable) {
            CommandBus.restore(handlerSnapshot)
            EventBus.restore(subscriberSnapshot)
            throw e
        }

        log.info("Started $sourceName!")
        return components.values
    }

    /**
     * Stops the framework by clearing all command handlers and event
     * subscribers and cancelling the default event scope. The next [start]
     * begins from an empty registration state.
     */
    fun stop() {
        CommandBus.clear()
        EventBus.clear()
        EventGateway.resetDefaultScope()
        log.info("Stopped framework")
    }

    /** Alias for [stop]. */
    fun reset() = stop()

    /** Clears cached classpath and method metadata so the next start rescans components. */
    fun clearCache() {
        DependencyInjector.clearCache()
        CommandService.clearCache()
        EventService.clearCache()
        InitializerService.clearCache()
    }

    /**
     * Returns a snapshot of all currently registered command handlers and event
     * subscribers, including their source component classes, method names,
     * handled types, and priorities.
     */
    fun diagnostics(): FrameworkDiagnostics =
        FrameworkDiagnostics(
            commandHandlers = CommandBus.describeHandlers(),
            eventSubscribers = EventBus.describeSubscribers()
        )
}
