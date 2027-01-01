package de.maucon.mauconframework.di.annotation

/**
 * Selects an injectable component by [name].
 *
 * Names are matched case-insensitively. A qualified dependency must match the
 * component name; there is no fallback to an unnamed component of the same type.
 *
 * ```kotlin
 * @Injectable
 * class Consumer(@Qualifier("primary") val service: Service)
 * ```
 *
 * @property name component name, matched case-insensitively.
 */
@Target(AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
annotation class Qualifier(
    val name: String
)
