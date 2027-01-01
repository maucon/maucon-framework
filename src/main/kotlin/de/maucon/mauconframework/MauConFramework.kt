package de.maucon.mauconframework

import de.maucon.mauconframework.command.CommandBus
import de.maucon.mauconframework.command.service.CommandService
import de.maucon.mauconframework.di.RuntimeScopeRegistry
import de.maucon.mauconframework.di.exception.MauConFrameworkException
import de.maucon.mauconframework.di.service.ComponentSessionRegistry
import de.maucon.mauconframework.di.service.DependencyInjector
import de.maucon.mauconframework.di.service.InstantiatedComponents
import de.maucon.mauconframework.event.EventBus
import de.maucon.mauconframework.event.EventGateway
import de.maucon.mauconframework.event.service.EventService
import de.maucon.mauconframework.initializer.service.InitializerService
import de.maucon.mauconframework.query.QueryBus
import de.maucon.mauconframework.query.service.QueryService
import org.slf4j.LoggerFactory

/**
 * Entry point for starting and stopping the framework.
 *
 * The framework keeps command, query, and event registrations process-wide. Use [stop]
 * between independent starts.
 *
 * ```kotlin
 * val components = MauConFramework.start(MyApplication::class.java)
 * // ...
 * MauConFramework.stop()
 * ```
 */
object MauConFramework {
    private val log = LoggerFactory.getLogger(MauConFramework::class.java)

    /**
     * Scans the package of [baseClass], instantiates components, registers
     * handlers, and runs initializers. Registrations are rolled back if startup
     * fails.
     *
     * @param baseClass class whose package is scanned.
     * @return all initialized components.
     */
    fun start(baseClass: Class<*>): Collection<Any> =
        startComponents(sourceName = baseClass.simpleName) {
            DependencyInjector.instantiateClasses(baseClass)
        }

    /**
     * Starts with an explicit set of `@Injectable` and `@Configuration` classes.
     *
     * @param componentClasses component and configuration classes to process.
     * @return all initialized components.
     */
    fun start(componentClasses: Collection<Class<*>>): Collection<Any> =
        startComponents(sourceName = "explicit component list") {
            DependencyInjector.instantiateClasses(componentClasses)
        }

    /**
     * Scans the package of [baseClass] and also processes [componentClasses].
     *
     * @param baseClass class whose package is scanned.
     * @param componentClasses additional classes to process.
     * @return all initialized components.
     */
    fun start(
        baseClass: Class<*>,
        componentClasses: Collection<Class<*>>
    ): Collection<Any> =
        startComponents(sourceName = baseClass.simpleName) {
            DependencyInjector.instantiateClasses(baseClass, componentClasses)
        }

    private fun startComponents(
        sourceName: String,
        instantiate: () -> InstantiatedComponents
    ): Collection<Any> {
        val scopeSnapshot = RuntimeScopeRegistry.snapshot()
        val instantiated = try {
            instantiate()
        } catch (e: Throwable) {
            RuntimeScopeRegistry.closeOpenedAfter(scopeSnapshot)
            throw e
        }

        val components = instantiated.components
        val handlerSnapshot = CommandBus.snapshot()
        val queryHandlerSnapshot = QueryBus.snapshot()
        val subscriberSnapshot = EventBus.snapshot()

        try {
            EventService.registerEvents(components)
            CommandService.registerCommands(components)
            QueryService.registerQueries(components)
            InitializerService.runInitializers(components, instantiated.session)
        } catch (e: Exception) {
            ComponentSessionRegistry.deactivate(instantiated.session)
            CommandBus.restore(handlerSnapshot)
            QueryBus.restore(queryHandlerSnapshot)
            EventBus.restore(subscriberSnapshot)
            RuntimeScopeRegistry.closeOpenedAfter(scopeSnapshot)

            if (e is MauConFrameworkException) throw e
            throw MauConFrameworkException("Framework startup failed: ${e.message}", e)
        } catch (e: Throwable) {
            ComponentSessionRegistry.deactivate(instantiated.session)
            CommandBus.restore(handlerSnapshot)
            QueryBus.restore(queryHandlerSnapshot)
            EventBus.restore(subscriberSnapshot)
            RuntimeScopeRegistry.closeOpenedAfter(scopeSnapshot)
            throw e
        }

        log.info("Started $sourceName!")
        return components.values
    }

    /**
     * Clears all registrations, closes runtime scopes, and resets the default event scope.
     * Components and providers from previous starts are invalidated.
     */
    fun stop() {
        CommandBus.clear()
        QueryBus.clear()
        EventBus.clear()
        ComponentSessionRegistry.deactivateAll()
        RuntimeScopeRegistry.closeAll()
        EventGateway.resetDefaultScope()
        log.info("Stopped framework")
    }

    /** Clears cached scan and method metadata. */
    fun clearCache() {
        DependencyInjector.clearCache()
        CommandService.clearCache()
        QueryService.clearCache()
        EventService.clearCache()
        InitializerService.clearCache()
    }

    /**
     * Returns currently registered handlers and subscribers.
     *
     * @return a snapshot of the framework registrations.
     */
    fun diagnostics(): FrameworkDiagnostics =
        FrameworkDiagnostics(
            commandHandlers = CommandBus.describeHandlers(),
            eventSubscribers = EventBus.describeSubscribers(),
            queryHandlers = QueryBus.describeHandlers()
        )
}
