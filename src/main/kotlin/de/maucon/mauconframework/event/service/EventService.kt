package de.maucon.mauconframework.event.service

import de.maucon.mauconframework.di.data.ComponentDefinition
import de.maucon.mauconframework.event.EventBus
import de.maucon.mauconframework.event.EventSubscriber
import de.maucon.mauconframework.event.EventSubscriberData
import de.maucon.mauconframework.event.exception.InvalidEventSubscriberParameterSizeException
import de.maucon.mauconframework.reflection.ReflectiveInvoker
import org.slf4j.LoggerFactory
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap

internal object EventService {
    private val log = LoggerFactory.getLogger(EventService::class.java)
    private val methodCache = ConcurrentHashMap<Class<*>, List<EventSubscriberMethod>>()

    internal fun registerEvents(components: Map<ComponentDefinition, Any>) {
        val subscriberInfos = gatherEventSubscriberInfos(components)
        log.debug("Registering ${subscriberInfos.size} event subscribers")

        subscriberInfos.forEach {
            log.debug(
                "Register subscriber for '{}' in '{}' of {}",
                it.eventType.simpleName,
                it.methodName,
                it.componentDefinition
            )
            it.registerSubscriber()
        }
    }

    internal fun clearCache() {
        methodCache.clear()
    }

    private fun gatherEventSubscriberInfos(components: Map<ComponentDefinition, Any>): List<EventSubscriberInfo> =
        components.flatMap { [componentDefinition, instance] ->
            eventSubscriberMethods(componentDefinition.type).map {
                mapToEventSubscriberInfo(it, componentDefinition, instance)
            }
        }

    private fun eventSubscriberMethods(componentType: Class<*>): List<EventSubscriberMethod> =
        methodCache.computeIfAbsent(componentType) { type ->
            type.methods
                .filterNot { it.isBridge || it.isSynthetic }
                .filter { it.isAnnotationPresent(EventSubscriber::class.java) }
                .map { mapToEventSubscriberMethod(it, type) }
        }

    private fun mapToEventSubscriberMethod(
        method: Method,
        componentType: Class<*>
    ): EventSubscriberMethod {
        val annotation = requireNotNull(method.getAnnotation(EventSubscriber::class.java)) {
            "Method ${method.name} is not annotated with @${EventSubscriber::class.simpleName}"
        }

        val parameters = method.parameterTypes
        if (parameters.size != 1) {
            throw InvalidEventSubscriberParameterSizeException(
                "Event subscriber '${method}' of ${componentType.simpleName} (${componentType}) must have exactly one parameter, but has ${parameters.size}"
            )
        }

        @Suppress("UNCHECKED_CAST")
        val eventType = parameters.first() as Class<Any>

        return EventSubscriberMethod(
            method = method,
            eventType = eventType,
            isSync = !annotation.async
        )
    }

    private fun mapToEventSubscriberInfo(
        method: EventSubscriberMethod,
        componentDefinition: ComponentDefinition,
        instance: Any
    ): EventSubscriberInfo {
        val invoker = ReflectiveInvoker(method.method, instance)

        val subscriberData = EventSubscriberData(
            componentDefinition.type,
            method.method.name,
            method.eventType,
            method.isSync
        ) { event -> invoker.invoke(arrayOf(event)) }

        val registerSubscriber = { EventBus.subscribe(subscriberData) }
        return EventSubscriberInfo(componentDefinition, method.method.name, method.eventType, registerSubscriber)
    }

    private data class EventSubscriberMethod(
        val method: Method,
        val eventType: Class<Any>,
        val isSync: Boolean
    )
}
