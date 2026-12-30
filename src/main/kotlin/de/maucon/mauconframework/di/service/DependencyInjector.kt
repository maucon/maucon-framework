package de.maucon.mauconframework.di.service

import de.maucon.mauconframework.di.annotation.Configuration
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.di.data.ComponentDefinition
import de.maucon.mauconframework.di.exception.ComponentInstantiationException
import de.maucon.mauconframework.di.exception.CyclicDependencyException
import de.maucon.mauconframework.di.exception.ResolveComponentException
import de.maucon.mauconframework.di.exception.UnresolvedDependencyException
import io.github.classgraph.ClassGraph
import io.github.classgraph.ClassInfoList
import org.slf4j.LoggerFactory

private val log = LoggerFactory.getLogger(DependencyInjector::class.java)

internal object DependencyInjector {
    internal fun instantiateClasses(startingClass: Class<*>): Map<ComponentDefinition, Any> {
        val classLoader = startingClass.classLoader
        val (injectableClasses, configurationClasses) = scanForAnnotatedClasses(startingClass, classLoader)

        log.debug("Found ${injectableClasses.size} injectable classes")
        log.debug("Found ${configurationClasses.size} configuration classes")

        val componentDefinitions =
            ComponentDefinitionCreator.mapInjectableClassesToComponentDefinition(injectableClasses) +
                    ComponentDefinitionCreator.mapConfigurationClassesToComponentDefinition(
                        configurationClasses,
                        injectableClasses
                    )

        val components = instantiateComponents(componentDefinitions)
        log.debug("Resolved ${components.size} components")

        return components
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
            .toSet()

    private fun instantiateComponents(componentDefinitions: List<ComponentDefinition>): Map<ComponentDefinition, Any> {
        val instances = mutableMapOf<ComponentDefinition, Any>()
        val resolving = mutableSetOf<ComponentDefinition>()

        for (definition in componentDefinitions) {
            try {
                resolveComponent(componentDefinitions, instances, resolving, definition)
            } catch (e: Exception) {
                throw ResolveComponentException("Error resolving component: ${definition}. Cause: ${e.message}", e)
            }
        }

        return instances
    }

    private fun resolveComponent(
        componentDefinitions: List<ComponentDefinition>,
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
            val resolvedDependencies = resolvingDefinition.dependencies.map { dependency ->
                if (dependency.isLogger) {
                    return@map LoggerResolver.resolve(resolvingDefinition.loggerType, dependency)
                }

                val dependencyDefinition = DependencyMatcher
                    .getComponentDefinitionByDependencyQualifier(resolvingDefinition, componentDefinitions, dependency)
                    ?: throw UnresolvedDependencyException(
                        "Unresolved dependency: $dependency required by $resolvingDefinition"
                    )

                resolveComponent(componentDefinitions, instances, resolving, dependencyDefinition)
            }.toTypedArray()

            val instance = try {
                resolvingDefinition.constructor(resolvedDependencies)
            } catch (e: Exception) {
                throw ComponentInstantiationException("Failed to instantiate component: $resolvingDefinition", e)
            }

            instances[resolvingDefinition] = instance
            return instance
        } finally {
            resolving.remove(resolvingDefinition)
        }
    }
}
