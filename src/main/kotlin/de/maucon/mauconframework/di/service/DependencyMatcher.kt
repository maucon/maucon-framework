package de.maucon.mauconframework.di.service

import de.maucon.mauconframework.di.data.ComponentDefinition
import de.maucon.mauconframework.di.data.DependencyQualifier
import de.maucon.mauconframework.di.exception.AmbiguousDependencyException

/**
 * Finds the component that satisfies a dependency.
 *
 * A dependency with a qualifier must match both type and name exactly. An
 * unqualified dependency falls back to a unique component of the requested
 * type. Multiple candidates at either stage are rejected as ambiguous.
 */
internal object DependencyMatcher {
    internal fun getComponentDefinitionByDependencyQualifier(
        parentComponentDefinition: ComponentDefinition,
        componentDefinitions: Collection<ComponentDefinition>,
        dependencyQualifier: DependencyQualifier,
    ): ComponentDefinition? {
        if (dependencyQualifier.name != null) {
            val namedMatches = componentDefinitions
                .filter { it.type == dependencyQualifier.type && it.name == dependencyQualifier.name }

            if (namedMatches.size == 1) return namedMatches.first()
            if (namedMatches.size > 1) {
                throw AmbiguousDependencyException(
                    "Multiple components found for dependency $dependencyQualifier for component $parentComponentDefinition."
                )
            }

            return null
        }

        val typeMatches = componentDefinitions.filter { it.type == dependencyQualifier.type }

        if (typeMatches.size == 1) return typeMatches.first()
        if (typeMatches.size > 1) {
            throw AmbiguousDependencyException(
                "Multiple components found for dependency by type $dependencyQualifier for component $parentComponentDefinition. Specify a matching unique name with @Qualifier."
            )
        }

        return null
    }
}
