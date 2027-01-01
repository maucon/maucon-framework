package de.maucon.mauconframework.initializer


/**
 * Marks a public method to run after components are created and handlers are registered.
 *
 * Lower [priority] values run first. The method may declare dependencies as
 * parameters; Kotlin default parameter values are not applied. Only public
 * methods are discovered.
 *
 * ```kotlin
 * @Injectable
 * class Service {
 *     @Initializer
 *     fun setup() { ... }
 * }
 * ```
 *
 * @property priority execution order; lower values run first.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class Initializer(
    val priority: Int = Int.MAX_VALUE
)
