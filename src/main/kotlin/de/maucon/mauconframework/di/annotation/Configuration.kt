package de.maucon.mauconframework.di.annotation

/**
 * Marks a class that provides `@Injectable` factory methods.
 *
 * ```kotlin
 * @Configuration
 * class AppConfig {
 *     @Injectable
 *     fun repository(): UserRepository = ...
 * }
 * ```
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class Configuration
