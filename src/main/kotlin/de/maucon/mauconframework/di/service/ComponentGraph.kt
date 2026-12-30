package de.maucon.mauconframework.di.service

import de.maucon.mauconframework.di.data.ComponentDefinition
import de.maucon.mauconframework.di.data.DependencyQualifier
import de.maucon.mauconframework.di.exception.AmbiguousDependencyException

/**
 * Indexes component definitions by type and by type + name.
 *
 * Building the graph once avoids re-scanning the complete definition list for
 * every dependency. A dependency with a qualifier must match both type and name
 * exactly. An unqualified dependency resolves only when exactly one component
 * has the requested type.
 */
internal class ComponentGraph(val definitions: List<ComponentDefinition>) {
    private val definitionsByType = definitions.groupBy { it.type }
    private val definitionsByTypeAndName = definitions.groupBy { ComponentKey(it.type, it.name) }

    internal fun resolve(
        parentComponentDefinition: ComponentDefinition,
        dependencyQualifier: DependencyQualifier
    ): ComponentDefinition? {
        if (dependencyQualifier.name != null) {
            val namedMatches = definitionsByTypeAndName[
                ComponentKey(dependencyQualifier.type, dependencyQualifier.name)
            ].orEmpty()

            if (namedMatches.size == 1) return namedMatches.first()
            if (namedMatches.size > 1) {
                throw AmbiguousDependencyException(
                    "Multiple components found for dependency $dependencyQualifier for component $parentComponentDefinition."
                )
            }

            return null
        }

        val typeMatches = definitionsByType[dependencyQualifier.type].orEmpty()

        if (typeMatches.size == 1) return typeMatches.first()
        if (typeMatches.size > 1) {
            throw AmbiguousDependencyException(
                "Multiple components found for dependency by type $dependencyQualifier for component $parentComponentDefinition. Specify a matching unique name with @Qualifier."
            )
        }

        return null
    }

    private data class ComponentKey(
        val type: Class<*>,
        val name: String
    )
}
