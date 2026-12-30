package de.maucon.mauconframework.di.annotation

/**
 * Selects an injectable component by [name].
 *
 * The name must match exactly; there is no type fallback for qualified dependencies.
 */
@Target(AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
annotation class Qualifier(
    val name: String
)
