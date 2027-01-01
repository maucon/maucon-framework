package de.maucon.mauconframework.event

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * Publishes events through [EventBus].
 *
 * Asynchronous subscribers use a default scope on [Dispatchers.IO] unless
 * changed with [setDefaultDispatcher].
 *
 * ```kotlin
 * EventGateway.publish(UserCreatedEvent("42"))
 * ```
 */
object EventGateway {
    private val scopeLock = Any()

    private var defaultDispatcher: CoroutineDispatcher = Dispatchers.IO

    /** Scope used by [publish] without an explicit scope. */
    @Volatile
    private var defaultScope = createDefaultScope(defaultDispatcher)

    /**
     * Publishes [event] using the default event scope.
     *
     * @param event event to publish.
     */
    fun <T : Any> publish(event: T) {
        EventBus.publish(event, defaultScope)
    }

    /**
     * Publishes [event] using [scope] for asynchronous subscribers.
     *
     * @param event event to publish.
     * @param scope scope used for asynchronous subscribers.
     */
    fun <T : Any> publish(
        event: T,
        scope: CoroutineScope,
    ) {
        EventBus.publish(event, scope)
    }

    /**
     * Sets the dispatcher used by the default event scope.
     *
     * The current default scope is cancelled and recreated. The setting is
     * preserved across framework stops and restarts.
     *
     * @param dispatcher dispatcher for the default asynchronous scope.
     */
    fun setDefaultDispatcher(dispatcher: CoroutineDispatcher) {
        synchronized(scopeLock) {
            defaultDispatcher = dispatcher
            defaultScope.cancel()
            defaultScope = createDefaultScope(dispatcher)
        }
    }

    internal fun resetDefaultScope() {
        synchronized(scopeLock) {
            defaultScope.cancel()
            defaultScope = createDefaultScope(defaultDispatcher)
        }
    }

    private fun createDefaultScope(dispatcher: CoroutineDispatcher) =
        CoroutineScope(SupervisorJob() + dispatcher)
}
