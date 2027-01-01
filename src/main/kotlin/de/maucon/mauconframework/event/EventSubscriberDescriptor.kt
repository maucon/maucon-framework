package de.maucon.mauconframework.event

/**
 * Description of a registered event subscriber.
 *
 * @property subscriberClassType component class that owns the subscriber.
 * @property subscriberMethodName subscriber method name.
 * @property eventType handled event type.
 * @property isSync whether the subscriber runs synchronously.
 */
data class EventSubscriberDescriptor(
    val subscriberClassType: Class<*>,
    val subscriberMethodName: String,
    val eventType: Class<*>,
    val isSync: Boolean
)
