package de.maucon.mauconframework.di.data

/** Description of an injectable component. */
internal data class ComponentDefinition(
    val type: Class<*>,
    val name: String,
    val dependencies: List<DependencyQualifier>,
    val constructor: (Array<Any?>) -> Any,
    /** Class that owns the constructor or factory method, used for logger naming. */
    val loggerType: Class<*> = type
) {
    override fun toString() = "'$name': ${type.simpleName} ($type)"
}
