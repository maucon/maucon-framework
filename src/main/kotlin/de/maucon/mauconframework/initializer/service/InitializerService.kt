package de.maucon.mauconframework.initializer.service

import de.maucon.mauconframework.di.data.ComponentDefinition
import de.maucon.mauconframework.di.data.DependencyQualifier
import de.maucon.mauconframework.di.service.ComponentDefinitionCreator.mapParameterToDependencyQualifier
import de.maucon.mauconframework.di.service.ComponentGraph
import de.maucon.mauconframework.di.service.ComponentSession
import de.maucon.mauconframework.di.service.LoggerResolver
import de.maucon.mauconframework.initializer.Initializer
import de.maucon.mauconframework.initializer.exception.InitializeMethodInvocationException
import de.maucon.mauconframework.initializer.exception.InitializeMethodUnresolvedDependencyException
import de.maucon.mauconframework.reflection.ReflectiveInvoker
import de.maucon.mauconframework.reflection.unwrapInvocationTargetException
import org.slf4j.LoggerFactory
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap

internal object InitializerService {
    private val log = LoggerFactory.getLogger(InitializerService::class.java)
    private val methodCache = ConcurrentHashMap<Class<*>, List<InitializerMethod>>()
    private val initializerOrder = compareBy<InitializerInfo>(
        { it.priority },
        { it.componentDefinition.type.name },
        { it.methodName }
    )

    internal fun runInitializers(
        components: Map<ComponentDefinition, Any>,
        session: ComponentSession
    ) {
        val graph = session.graph
        val initializerInfos = gatherInitializerInfo(graph, components, session)
        log.debug("Found ${initializerInfos.size} initializers")

        initializerInfos
            .sortedWith(initializerOrder)
            .forEach { info ->
                log.debug("Running initializer '{}' of {}", info.methodName, info.componentDefinition)

                try {
                    info.runnable()
                } catch (e: Exception) {
                    throw InitializeMethodInvocationException(
                        "Failed to invoke @${Initializer::class.simpleName} method '${info.methodName}' of component ${info.componentDefinition}",
                        e.unwrapInvocationTargetException()
                    )
                }
            }
    }

    internal fun clearCache() {
        methodCache.clear()
    }

    private fun gatherInitializerInfo(
        graph: ComponentGraph,
        components: Map<ComponentDefinition, Any>,
        session: ComponentSession
    ): List<InitializerInfo> =
        components.flatMap { [componentDefinition, instance] ->
            initializerMethods(componentDefinition.type).map {
                mapToInitializerInfo(it, componentDefinition, graph, components, session, instance)
            }
        }

    private fun initializerMethods(componentType: Class<*>): List<InitializerMethod> =
        methodCache.computeIfAbsent(componentType) { type ->
            type.methods
                .filterNot { it.isBridge || it.isSynthetic }
                .filter { it.isAnnotationPresent(Initializer::class.java) }
                .map { mapToInitializerMethod(it) }
        }

    private fun mapToInitializerMethod(method: Method): InitializerMethod {
        val initializer = requireNotNull(method.getAnnotation(Initializer::class.java)) {
            "Method ${method.name} is not annotated with @${Initializer::class.simpleName}"
        }
        val dependencies = method.parameters.map { mapParameterToDependencyQualifier(it) }

        return InitializerMethod(method, initializer.priority, dependencies)
    }

    private fun mapToInitializerInfo(
        method: InitializerMethod,
        componentDefinition: ComponentDefinition,
        graph: ComponentGraph,
        components: Map<ComponentDefinition, Any>,
        session: ComponentSession,
        instance: Any
    ): InitializerInfo {
        val parameters = Array<Any?>(method.dependencies.size) { index ->
            resolveMethodParameter(
                method.method.name,
                componentDefinition,
                method.dependencies[index],
                graph,
                components,
                session
            )
        }
        val invoker = ReflectiveInvoker(method.method, instance)
        val runnable: () -> Unit = { invoker.invoke(parameters) }

        return InitializerInfo(componentDefinition, method.priority, method.method.name, runnable)
    }

    private fun resolveMethodParameter(
        methodName: String,
        componentDefinition: ComponentDefinition,
        dependencyQualifier: DependencyQualifier,
        graph: ComponentGraph,
        components: Map<ComponentDefinition, Any>,
        session: ComponentSession
    ): Any {
        if (dependencyQualifier.isLogger) {
            return LoggerResolver.resolve(componentDefinition.type, dependencyQualifier)
        }

        if (dependencyQualifier.isProvider) {
            return session.provider(componentDefinition, dependencyQualifier)
        }

        val matchingDefinition = graph.resolve(componentDefinition, dependencyQualifier)
            ?: throw InitializeMethodUnresolvedDependencyException(
                "Unresolved dependency $dependencyQualifier for @${Initializer::class.simpleName} method '$methodName' of component $componentDefinition"
            )

        return components.getValue(matchingDefinition)
    }

    private data class InitializerMethod(
        val method: Method,
        val priority: Int,
        val dependencies: List<DependencyQualifier>
    )
}
