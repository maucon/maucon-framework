package de.maucon.mauconframework.di.data

/** Describes one injected dependency. */
internal data class DependencyQualifier(
    val type: Class<*>,
    val name: String?,
    val isLogger: Boolean = false,
    val isOptional: Boolean = false,
    val isProvider: Boolean = false
) {
    override fun toString() =
        "'$name': ${type.simpleName} ${if (isLogger) "[LOGGER]" else ""} ${if (isProvider) "[PROVIDER]" else ""} ${if (isOptional) "[OPTIONAL]" else ""} ($type)"
}
