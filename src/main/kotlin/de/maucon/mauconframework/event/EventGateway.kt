package de.maucon.mauconframework.event

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * Publishes events through [EventBus].
 *
 * ```kotlin
 * EventGateway.publish(UserCreatedEvent("42"))
 * ```
 */
object EventGateway {
    private val scopeLock = Any()

    /** Scope used by [publish] without an explicit scope. */
    @Volatile
    private var defaultScope = createDefaultScope()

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

    internal fun resetDefaultScope() {
        synchronized(scopeLock) {
            defaultScope.cancel()
            defaultScope = createDefaultScope()
        }
    }

    private fun createDefaultScope() = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}
