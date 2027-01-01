package de.maucon.mauconframework.di.service

import de.maucon.mauconframework.di.Provider
import de.maucon.mauconframework.di.RuntimeScopeRegistry
import de.maucon.mauconframework.di.data.ComponentDefinition
import de.maucon.mauconframework.di.data.DependencyQualifier
import de.maucon.mauconframework.di.exception.ComponentInstantiationException
import de.maucon.mauconframework.di.exception.CyclicDependencyException
import de.maucon.mauconframework.di.exception.ResolveComponentException
import de.maucon.mauconframework.di.exception.UnresolvedDependencyException
import de.maucon.mauconframework.reflection.unwrapInvocationTargetException
import org.slf4j.LoggerFactory

internal class ComponentSession(val graph: ComponentGraph) {
    private val log = LoggerFactory.getLogger(ComponentSession::class.java)
    private val lock = Any()
    private val instances = LinkedHashMap<ComponentDefinition, Any>()
    private val resolving = HashSet<ComponentDefinition>()

    private var active = true

    fun deactivate() {
        synchronized(lock) { active = false }
    }

    fun instantiate(): Map<ComponentDefinition, Any> = synchronized(lock) {
        for (definition in graph.definitions) {
            try {
                resolveLocked(definition)
            } catch (e: Exception) {
                throw ResolveComponentException(
                    "Error resolving component: $definition. Cause: ${e.message}",
                    e
                )
            }
        }

        LinkedHashMap(instances)
    }

    fun provider(parent: ComponentDefinition, dependency: DependencyQualifier): Provider<Any> =
        Provider { resolveProvider(parent, dependency) }

    private fun resolveProvider(parent: ComponentDefinition, dependency: DependencyQualifier): Any =
        synchronized(lock) {
            if (!active) {
                throw UnresolvedDependencyException(
                    "Provider $dependency required by $parent is unavailable because the framework is not running"
                )
            }

            RuntimeScopeRegistry.resolve(dependency.type, dependency.name)?.let { return@synchronized it }

            val dependencyDefinition = graph.resolve(parent, dependency)
                ?: throw UnresolvedDependencyException(
                    "Unresolved dependency $dependency for provider required by $parent. No runtime scope binding or unique component is available."
                )

            instances[dependencyDefinition] ?: run {
                if (dependencyDefinition in resolving) {
                    throw CyclicDependencyException(
                        "Cyclic dependency detected while resolving provider $dependency for component: $parent"
                    )
                }
                resolveLocked(dependencyDefinition)
            }
        }

    private fun resolveLocked(definition: ComponentDefinition): Any {
        instances[definition]?.let { return it }

        log.debug("Instantiating component {} with dependencies {}", definition, definition.dependencies)

        if (definition in resolving) {
            throw CyclicDependencyException("Cyclic dependency detected for component: $definition")
        }

        resolving.add(definition)

        try {
            val resolvedDependencies = Array<Any?>(definition.dependencies.size) { index ->
                val dependency = definition.dependencies[index]

                when {
                    dependency.isLogger -> LoggerResolver.resolve(definition.loggerType, dependency)
                    dependency.isProvider -> provider(definition, dependency)
                    else -> {
                        val dependencyDefinition = graph.resolve(definition, dependency)
                        if (dependencyDefinition == null) {
                            if (dependency.isOptional) return@Array null

                            throw UnresolvedDependencyException(
                                "Unresolved dependency: $dependency required by $definition"
                            )
                        }

                        resolveLocked(dependencyDefinition)
                    }
                }
            }

            val instance = try {
                definition.constructor(resolvedDependencies)
            } catch (e: Exception) {
                throw ComponentInstantiationException(
                    "Failed to instantiate component: $definition",
                    e.unwrapInvocationTargetException()
                )
            }

            instances[definition] = instance
            return instance
        } finally {
            resolving.remove(definition)
        }
    }
}

internal object ComponentSessionRegistry {
    private val sessions = ArrayList<ComponentSession>()

    @Synchronized
    fun track(session: ComponentSession) {
        sessions.add(session)
    }

    @Synchronized
    fun deactivate(session: ComponentSession) {
        session.deactivate()
        sessions.remove(session)
    }

    @Synchronized
    fun deactivateAll() {
        sessions.forEach { it.deactivate() }
        sessions.clear()
    }
}
