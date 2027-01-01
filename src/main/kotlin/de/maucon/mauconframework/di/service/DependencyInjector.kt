package de.maucon.mauconframework.di.service

import de.maucon.mauconframework.di.annotation.Configuration
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.di.data.ComponentDefinition
import de.maucon.mauconframework.di.exception.ComponentScanException
import de.maucon.mauconframework.di.exception.MauConFrameworkException
import io.github.classgraph.ClassGraph
import io.github.classgraph.ClassInfoList
import org.slf4j.LoggerFactory
import java.util.concurrent.ConcurrentHashMap

private val log = LoggerFactory.getLogger(DependencyInjector::class.java)

internal class InstantiatedComponents(
    val session: ComponentSession,
    val components: Map<ComponentDefinition, Any>
)

internal object DependencyInjector {
    private val scannedComponentsCache = ConcurrentHashMap<ComponentCacheKey, ScannedComponents>()

    internal fun instantiateClasses(startingClass: Class<*>): InstantiatedComponents {
        val components = instantiateComponents(componentGraphFor(startingClass))
        log.debug("Resolved ${components.components.size} components")

        return components
    }

    internal fun instantiateClasses(
        startingClass: Class<*>,
        componentClasses: Collection<Class<*>>
    ): InstantiatedComponents {
        val scanned = scannedComponentsFor(startingClass)
        val [extraInjectableClasses, extraConfigurationClasses] = classifyComponentClasses(componentClasses)

        val graph = if (extraInjectableClasses.isEmpty() && extraConfigurationClasses.isEmpty()) {
            scanned.graph
        } else {
            createComponentGraph(
                scanned.injectableClasses + extraInjectableClasses,
                scanned.configurationClasses + extraConfigurationClasses
            )
        }

        val components = instantiateComponents(graph)
        log.debug("Resolved ${components.components.size} components")

        return components
    }

    internal fun instantiateClasses(componentClasses: Collection<Class<*>>): InstantiatedComponents {
        val [injectableClasses, configurationClasses] = classifyComponentClasses(componentClasses)
        val graph = try {
            createComponentGraph(injectableClasses, configurationClasses)
        } catch (e: MauConFrameworkException) {
            throw e
        } catch (e: Exception) {
            throw ComponentScanException("Error processing explicit component list", e)
        }

        val components = instantiateComponents(graph)
        log.debug("Resolved ${components.components.size} components")

        return components
    }

    internal fun clearCache() {
        scannedComponentsCache.clear()
    }

    private fun componentGraphFor(startingClass: Class<*>): ComponentGraph =
        scannedComponentsFor(startingClass).graph

    private fun scannedComponentsFor(startingClass: Class<*>): ScannedComponents {
        val key = ComponentCacheKey(startingClass.packageName, startingClass.classLoader)
        scannedComponentsCache[key]?.let {
            log.debug("Using cached component definitions for package '${key.packageName}'")
            return it
        }

        val scanned = buildScannedComponents(startingClass)
        return scannedComponentsCache.putIfAbsent(key, scanned) ?: scanned
    }

    private fun buildScannedComponents(startingClass: Class<*>): ScannedComponents {
        val classLoader = startingClass.classLoader

        return try {
            val [injectableClasses, configurationClasses] = scanForAnnotatedClasses(startingClass, classLoader)
            log.debug("Found ${injectableClasses.size} injectable classes")
            log.debug("Found ${configurationClasses.size} configuration classes")

            ScannedComponents(
                injectableClasses = injectableClasses,
                configurationClasses = configurationClasses,
                graph = createComponentGraph(injectableClasses, configurationClasses)
            )
        } catch (e: MauConFrameworkException) {
            throw e
        } catch (e: Exception) {
            throw ComponentScanException(
                "Error scanning components from package '${startingClass.packageName}'",
                e
            )
        }
    }

    private fun classifyComponentClasses(
        componentClasses: Collection<Class<*>>
    ): Pair<Set<Class<*>>, Set<Class<*>>> {
        val classes = componentClasses
            .filterNot { it.isInterface || it.isAnnotation }
            .toSet()

        return classes.filter { it.isAnnotationPresent(Injectable::class.java) }.toSet() to
                classes.filter { it.isAnnotationPresent(Configuration::class.java) }.toSet()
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

    private fun instantiateComponents(graph: ComponentGraph): InstantiatedComponents {
        val session = ComponentSession(graph)
        ComponentSessionRegistry.track(session)

        return try {
            InstantiatedComponents(session, session.instantiate())
        } catch (e: Throwable) {
            ComponentSessionRegistry.deactivate(session)
            throw e
        }
    }

    private data class ComponentCacheKey(
        val packageName: String,
        val classLoader: ClassLoader?
    )

    private data class ScannedComponents(
        val injectableClasses: Set<Class<*>>,
        val configurationClasses: Set<Class<*>>,
        val graph: ComponentGraph
    )
}
