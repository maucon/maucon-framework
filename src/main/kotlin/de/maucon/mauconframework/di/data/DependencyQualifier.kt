package de.maucon.mauconframework.di.data

/**
 * A qualifier for a dependency of a component.
 *
 * [isOptional] is true when the Kotlin parameter has a default value, allowing
 * the injector to omit it when no matching component exists.
 */
internal data class DependencyQualifier(
    val type: Class<*>,
    val name: String?,
    val isLogger: Boolean = false,
    val isOptional: Boolean = false
) {
    override fun toString() =
        "'$name': ${type.simpleName} ${if (isLogger) "[LOGGER]" else ""} ${if (isOptional) "[OPTIONAL]" else ""} ($type)"
}
