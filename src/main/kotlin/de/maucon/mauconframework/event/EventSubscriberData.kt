package de.maucon.mauconframework.event

/**
 * Registered event subscriber metadata.
 *
 * @property subscriberClassType component class that owns the subscriber.
 * @property subscriberMethodName subscriber method name.
 * @property eventType handled event type.
 * @property isSync whether the subscriber runs synchronously.
 * @property collector subscriber invocation.
 */
data class EventSubscriberData<T>(
    val subscriberClassType: Class<*>,
    val subscriberMethodName: String,
    val eventType: Class<T>,
    val isSync: Boolean,
    val collector: (T) -> Unit
)