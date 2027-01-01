package de.maucon.mauconframework.di.annotation

/**
 * Selects an injectable component by [name].
 *
 * The name must match exactly; there is no type fallback for qualified dependencies.
 *
 * ```kotlin
 * @Injectable
 * class Consumer(@Qualifier("primary") val service: Service)
 * ```
 *
 * @property name exact component name.
 */
@Target(AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
annotation class Qualifier(
    val name: String
)
