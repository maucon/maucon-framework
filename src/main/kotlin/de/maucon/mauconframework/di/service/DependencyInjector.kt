package de.maucon.mauconframework.di.service

import de.maucon.mauconframework.di.annotation.Configuration
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.di.data.ComponentDefinition
import de.maucon.mauconframework.di.exception.ComponentInstantiationException
import de.maucon.mauconframework.di.exception.ComponentScanException
import de.maucon.mauconframework.di.exception.CyclicDependencyException
import de.maucon.mauconframework.di.exception.MauConFrameworkException
import de.maucon.mauconframework.di.exception.ResolveComponentException
import de.maucon.mauconframework.di.exception.UnresolvedDependencyException
import de.maucon.mauconframework.reflection.unwrapInvocationTargetException
import io.github.classgraph.ClassGraph
import io.github.classgraph.ClassInfoList
import org.slf4j.LoggerFactory
import java.util.concurrent.ConcurrentHashMap

private val log = LoggerFactory.getLogger(DependencyInjector::class.java)

internal object DependencyInjector {
    private val componentGraphCache = ConcurrentHashMap<ComponentCacheKey, ComponentGraph>()

    internal fun instantiateClasses(startingClass: Class<*>): Map<ComponentDefinition, Any> {
        val graph = componentGraphFor(startingClass)
        val components = instantiateComponents(graph)
        log.debug("Resolved ${components.size} components")

        return components
    }

    internal fun instantiateClasses(componentClasses: Collection<Class<*>>): Map<ComponentDefinition, Any> {
        val classes = componentClasses
            .filterNot { it.isInterface || it.isAnnotation }
            .toSet()
        val injectableClasses = classes.filter { it.isAnnotationPresent(Injectable::class.java) }.toSet()
        val configurationClasses = classes.filter { it.isAnnotationPresent(Configuration::class.java) }.toSet()
        val graph = try {
            createComponentGraph(injectableClasses, configurationClasses)
        } catch (e: MauConFrameworkException) {
            throw e
        } catch (e: Exception) {
            throw ComponentScanException("Error processing explicit component list", e)
        }

        val components = instantiateComponents(graph)
        log.debug("Resolved ${components.size} components")

        return components
    }

    internal fun clearCache() {
        componentGraphCache.clear()
    }

    private fun componentGraphFor(startingClass: Class<*>): ComponentGraph {
        val key = ComponentCacheKey(startingClass.packageName, startingClass.classLoader)
        componentGraphCache[key]?.let {
            log.debug("Using cached component definitions for package '{}'", key.packageName)
            return it
        }

        val graph = buildComponentGraph(startingClass)
        return componentGraphCache.putIfAbsent(key, graph) ?: graph
    }

    private fun buildComponentGraph(startingClass: Class<*>): ComponentGraph {
        val classLoader = startingClass.classLoader

        return try {
            val [injectableClasses, configurationClasses] = scanForAnnotatedClasses(startingClass, classLoader)
            log.debug("Found ${injectableClasses.size} injectable classes")
            log.debug("Found ${configurationClasses.size} configuration classes")

            createComponentGraph(injectableClasses, configurationClasses)
        } catch (e: MauConFrameworkException) {
            throw e
        } catch (e: Exception) {
            throw ComponentScanException(
                "Error scanning components from package '${startingClass.packageName}'",
                e
            )
        }
    }

    private fun createComponentGraph(
        injectableClasses: Set<Class<*>>,
        configurationClasses: Set<Class<*>>
    ): ComponentGraph {
        val definitions = (
                ComponentDefinitionCreator.mapInjectableClassesToComponentDefinition(injectableClasses) +
                        ComponentDefinitionCreator.mapConfigurationClassesToComponentDefinition(
                            configurationClasses,
                            injectableClasses
                        )
                )
            .sortedWith(compareBy({ it.type.name }, { it.name }))

        return ComponentGraph(definitions)
    }

    private fun scanForAnnotatedClasses(
        startingClass: Class<*>,
        classLoader: ClassLoader?
    ): Pair<Set<Class<*>>, Set<Class<*>>> {
        val classGraph = ClassGraph()
            .enableClassInfo()
            .enableAnnotationInfo()

        if (classLoader != null) {
            classGraph.enableClassLoaders(classLoader)
        } else {
            classGraph.enableClasspath()
        }

        if (startingClass.packageName.isNotEmpty()) {
            classGraph.acceptPackages(startingClass.packageName)
        }

        return classGraph.scan().use { scanResult ->
            val injectableClasses = loadClasses(
                scanResult.getClassesWithAnnotation(Injectable::class.java),
                classLoader
            )
            val configurationClasses = loadClasses(
                scanResult.getClassesWithAnnotation(Configuration::class.java),
                classLoader
            )

            injectableClasses to configurationClasses
        }
    }

    private fun loadClasses(classInfos: ClassInfoList, classLoader: ClassLoader?): Set<Class<*>> =
        classInfos
            .filterNot { it.isInterface || it.isAnnotation }
            .map { Class.forName(it.name, true, classLoader) }
            .sortedBy { it.name }
            .toSet()

    private fun instantiateComponents(graph: ComponentGraph): Map<ComponentDefinition, Any> {
        val instances = mutableMapOf<ComponentDefinition, Any>()
        val resolving = mutableSetOf<ComponentDefinition>()

        for (definition in graph.definitions) {
            try {
                resolveComponent(graph, instances, resolving, definition)
            } catch (e: Exception) {
                throw ResolveComponentException("Error resolving component: ${definition}. Cause: ${e.message}", e)
            }
        }

        return instances
    }

    private fun resolveComponent(
        graph: ComponentGraph,
        instances: MutableMap<ComponentDefinition, Any>,
        resolving: MutableSet<ComponentDefinition>,
        resolvingDefinition: ComponentDefinition
    ): Any {
        instances[resolvingDefinition]?.let { return it }

        log.debug("Instantiating component: {} -> {}", resolvingDefinition, resolvingDefinition.dependencies)

        if (resolvingDefinition in resolving) {
            throw CyclicDependencyException("Cyclic dependency detected for component: $resolvingDefinition")
        }

        resolving.add(resolvingDefinition)

        try {
            val resolvedDependencies: Array<Any?> = resolvingDefinition.dependencies.map { dependency ->
                if (dependency.isLogger) {
                    return@map LoggerResolver.resolve(resolvingDefinition.loggerType, dependency)
                }

                val dependencyDefinition = graph.resolve(resolvingDefinition, dependency)
                if (dependencyDefinition == null) {
                    if (dependency.isOptional) return@map null

                    throw UnresolvedDependencyException(
                        "Unresolved dependency: $dependency required by $resolvingDefinition"
                    )
                }

                resolveComponent(graph, instances, resolving, dependencyDefinition)
            }.toTypedArray()

            val instance = try {
                resolvingDefinition.constructor(resolvedDependencies)
            } catch (e: Exception) {
                throw ComponentInstantiationException(
                    "Failed to instantiate component: $resolvingDefinition",
                    e.unwrapInvocationTargetException()
                )
            }

            instances[resolvingDefinition] = instance
            return instance
        } finally {
            resolving.remove(resolvingDefinition)
        }
    }

    private data class ComponentCacheKey(
        val packageName: String,
        val classLoader: ClassLoader?
    )
}
