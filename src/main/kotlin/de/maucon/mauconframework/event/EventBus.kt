package de.maucon.mauconframework.event

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.slf4j.LoggerFactory
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Holds registered event subscribers and publishes events to them.
 */
class EventBus internal constructor() {
    private val log = LoggerFactory.getLogger(EventBus::class.java)
    private val subscribers = CopyOnWriteArrayList<EventSubscriberData<out Any>>()

    /**
     * Notifies matching subscribers. Synchronous subscribers run on the
     * calling thread before asynchronous subscribers are launched in [scope].
     * Subscriber failures are logged and do not propagate to the publisher.
     */
    fun <T : Any> publish(event: T, scope: CoroutineScope) {
        val (syncSubscribers, asyncSubscribers) = subscribers
            .filter { it.eventType.isAssignableFrom(event::class.java) }
            .partition { it.isSync }

        syncSubscribers.forEach { invokeEventHandler(it, event) }
        asyncSubscribers.forEach { subscriber ->
            scope.launch {
                invokeEventHandler(subscriber, event)
            }
        }
    }

    /** Registers an event subscriber for future publications. */
    fun <T : Any> subscribe(subscriberData: EventSubscriberData<T>) {
        subscribers.add(subscriberData)
    }

    internal fun clear() {
        subscribers.clear()
    }

    private fun <T : Any> invokeEventHandler(
        handler: EventSubscriberData<out Any>,
        event: T
    ) {
        try {
            @Suppress("UNCHECKED_CAST")
            (handler as EventSubscriberData<T>).collector(event)
        } catch (e: Exception) {
            log.error(
                "Got exception in event subscriber '${handler.subscriberMethodName}(${handler.eventType})' of ${handler.subscriberClassType.simpleName} (${handler.subscriberClassType})",
                e.cause ?: e
            )
        }
    }
}
