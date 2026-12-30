package de.maucon.mauconframework.event

/** Description of a registered event subscriber. */
data class EventSubscriberDescriptor(
    val subscriberClassType: Class<*>,
    val subscriberMethodName: String,
    val eventType: Class<*>,
    val isSync: Boolean
)
