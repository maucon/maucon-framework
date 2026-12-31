package de.maucon.mauconframework.event

import de.maucon.mauconframework.reflection.unwrapInvocationTargetException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.slf4j.LoggerFactory
import java.util.concurrent.ConcurrentHashMap

/**
 * Holds registered event subscribers and publishes events to them.
 *
 * Subscribers run by class and method name.
 */
object EventBus {
    private val log = LoggerFactory.getLogger(EventBus::class.java)
    private val lock = Any()
    private val subscriberOrder = compareBy<EventSubscriberData<out Any>>(
        { it.subscriberClassType.name },
        { it.subscriberMethodName },
        { it.eventType.name }
    )

    @Volatile
    private var state = State(emptyList())

    /**
     * Notifies matching subscribers.
     *
     * Synchronous subscribers run on this thread; asynchronous subscribers are
     * launched in [scope]. Subscriber failures are logged.
     *
     * @param event event to publish.
     * @param scope scope used for asynchronous subscribers.
     */
    fun <T : Any> publish(event: T, scope: CoroutineScope) {
        val matching = state.matching(event::class.java)

        matching.sync.forEach { invokeEventHandler(it, event) }
        matching.async.forEach { subscriber ->
            scope.launch {
                invokeEventHandler(subscriber, event)
            }
        }
    }

    /**
     * Registers a subscriber. Duplicate registrations are logged.
     *
     * @param subscriberData subscriber to register.
     */
    fun <T : Any> subscribe(subscriberData: EventSubscriberData<T>) {
        val duplicate: Boolean

        synchronized(lock) {
            duplicate = state.subscribers.any {
                it.subscriberClassType == subscriberData.subscriberClassType &&
                        it.subscriberMethodName == subscriberData.subscriberMethodName &&
                        it.eventType == subscriberData.eventType
            }
            state = State((state.subscribers + subscriberData).sortedWith(subscriberOrder))
        }

        if (duplicate) {
            log.warn(
                "Event subscriber '{}' of {} for {} is already registered; registering it again",
                subscriberData.subscriberMethodName,
                subscriberData.subscriberClassType.name,
                subscriberData.eventType.name
            )
        }
    }

    /**
     * Returns descriptors for registered subscribers.
     *
     * @return registered subscriber descriptors.
     */
    fun describeSubscribers(): List<EventSubscriberDescriptor> =
        state.subscribers.map {
            EventSubscriberDescriptor(
                subscriberClassType = it.subscriberClassType,
                subscriberMethodName = it.subscriberMethodName,
                eventType = it.eventType,
                isSync = it.isSync
            )
        }

    internal fun clear() {
        synchronized(lock) {
            state = State(emptyList())
        }
    }

    internal fun snapshot(): List<EventSubscriberData<out Any>> = state.subscribers

    internal fun restore(snapshot: List<EventSubscriberData<out Any>>) {
        synchronized(lock) {
            state = State(snapshot.sortedWith(subscriberOrder))
        }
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
                e.unwrapInvocationTargetException()
            )
        }
    }

    private class State(val subscribers: List<EventSubscriberData<out Any>>) {
        private val matchingSubscribers = ConcurrentHashMap<Class<*>, MatchingSubscribers>()

        fun matching(eventType: Class<*>): MatchingSubscribers =
            matchingSubscribers.computeIfAbsent(eventType) { type ->
                val matching = subscribers.filter { it.eventType.isAssignableFrom(type) }
                MatchingSubscribers(
                    sync = matching.filter { it.isSync },
                    async = matching.filterNot { it.isSync }
                )
            }
    }

    private data class MatchingSubscribers(
        val sync: List<EventSubscriberData<out Any>>,
        val async: List<EventSubscriberData<out Any>>
    )
}
