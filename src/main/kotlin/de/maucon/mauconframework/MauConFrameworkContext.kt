package de.maucon.mauconframework

import de.maucon.mauconframework.command.CommandBus
import de.maucon.mauconframework.command.exception.CommandExecutionException
import de.maucon.mauconframework.event.EventBus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import java.util.concurrent.atomic.AtomicBoolean

/**
 * A started MauCon-Framework instance.
 *
 * The context owns the component collection, the command and event buses, and
 * the coroutine scope used for asynchronous event subscribers. Starting the
 * framework multiple times creates independent contexts; closing one context
 * does not affect the others.
 *
 * Calls to [dispatch] and [publish] fail after the context has been closed.
 * The context is also a [Collection] of its components, so existing code that
 * treats the result of [MauConFramework.start] as a component collection keeps
 * working.
 *
 * ### Usage
 * ```kotlin
 * MauConFramework.start(MyApplication::class.java).use { framework ->
 *     framework.dispatch(MyCommand())
 *     framework.publish(MyEvent())
 * }
 * ```
 */
class MauConFrameworkContext internal constructor(
    val components: List<Any>,
    val commandBus: CommandBus,
    val eventBus: EventBus,
    private val eventScope: CoroutineScope,
) : AutoCloseable, Collection<Any> by components {
    private val closed = AtomicBoolean(false)

    /** Returns whether [close] has been called. */
    val isClosed: Boolean
        get() = closed.get()

    /**
     * Dispatches [command] through this context's [commandBus].
     *
     * @throws CommandExecutionException if a command handler fails.
     * @throws IllegalStateException if this context has been closed.
     */
    fun <T : Any> dispatch(command: T): T {
        checkOpen()
        return commandBus.dispatch(command)
    }

    /**
     * Publishes [event] through this context's [eventBus], using the context's
     * coroutine scope for asynchronous subscribers.
     *
     * @throws IllegalStateException if this context has been closed.
     */
    fun <T : Any> publish(event: T) {
        checkOpen()
        eventBus.publish(event, eventScope)
    }

    /**
     * Publishes [event] through this context's [eventBus], using [scope] for
     * asynchronous subscribers.
     *
     * @throws IllegalStateException if this context has been closed.
     */
    fun <T : Any> publish(event: T, scope: CoroutineScope) {
        checkOpen()
        eventBus.publish(event, scope)
    }

    /** Stops this context. Equivalent to [close]. */
    fun stop() = close()

    /**
     * Cancels the context's event scope and clears all command handlers and
     * event subscribers. Calling this function more than once has no effect.
     */
    override fun close() {
        if (!closed.compareAndSet(false, true)) return

        eventScope.cancel()
        commandBus.clear()
        eventBus.clear()
    }

    private fun checkOpen() {
        check(!isClosed) { "MauConFrameworkContext is closed" }
    }
}
