package de.maucon.mauconframework.event.service

import de.maucon.mauconframework.di.data.ComponentDefinition
import de.maucon.mauconframework.event.EventBus
import de.maucon.mauconframework.event.EventSubscriber
import de.maucon.mauconframework.event.EventSubscriberData
import de.maucon.mauconframework.event.exception.InvalidEventSubscriberParameterSizeException
import org.slf4j.LoggerFactory
import java.lang.reflect.Method

internal object EventService {
    private val log = LoggerFactory.getLogger(EventService::class.java)

    internal fun registerEvents(
        eventBus: EventBus,
        components: Map<ComponentDefinition, Any>
    ) {
        val subscriberInfos = gatherEventSubscriberInfos(eventBus, components)
        log.debug("Registering ${subscriberInfos.size} event subscriber")

        subscriberInfos.forEach {
            log.debug("Register subscriber for '{}' in '{}' of {}", it.eventType.simpleName, it.methodName, it.componentDefinition)
            it.registerSubscriber()
        }
    }

    private fun gatherEventSubscriberInfos(
        eventBus: EventBus,
        components: Map<ComponentDefinition, Any>
    ): List<EventSubscriberInfo> =
        components.flatMap { (componentDefinition, instance) ->
            componentDefinition.type.methods
                .filter { it.isAnnotationPresent(EventSubscriber::class.java) }
                .map { mapToEventSubscriberInfo(eventBus, it, componentDefinition, instance) }
        }

    private fun mapToEventSubscriberInfo(
        eventBus: EventBus,
        method: Method,
        componentDefinition: ComponentDefinition,
        instance: Any
    ): EventSubscriberInfo {
        val annotation = requireNotNull(method.getAnnotation(EventSubscriber::class.java)) {
            "Method ${method.name} is not annotated with @${EventSubscriber::class.simpleName}"
        }

        val parameters = method.parameterTypes
        if (parameters.size != 1) {
            throw InvalidEventSubscriberParameterSizeException(
                "Event subscriber '${method}' of ${componentDefinition.type.simpleName} (${componentDefinition.type}) must have exactly one parameter, but has ${parameters.size}"
            )
        }

        @Suppress("UNCHECKED_CAST")
        val eventType = parameters.first() as Class<Any>

        method.isAccessible = true

        val subscriberData = EventSubscriberData(
            componentDefinition.type,
            method.name,
            eventType,
            annotation.sync
        ) { method.invoke(instance, it) }

        val registerSubscriber = { eventBus.subscribe(subscriberData) }
        return EventSubscriberInfo(componentDefinition, method.name, eventType, registerSubscriber)
    }
}
