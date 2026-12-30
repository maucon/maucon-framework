package de.maucon.mauconframework.event

/**
 * A read-only description of a registered event subscriber.
 *
 * Used by [EventBus.describeSubscribers] and framework diagnostics.
 */
data class EventSubscriberDescriptor(
    val subscriberClassType: Class<*>,
    val subscriberMethodName: String,
    val eventType: Class<*>,
    val isSync: Boolean
)
