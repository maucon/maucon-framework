package de.maucon.mauconframework.di

import de.maucon.mauconframework.di.exception.AmbiguousDependencyException
import de.maucon.mauconframework.di.exception.UnresolvedDependencyException

/**
 * Lazy handle for a dependency that can be supplied after application startup.
 *
 * A [Provider] can be injected into constructors, `@Configuration` factory methods,
 * and `@Initializer` methods. Its value is resolved on every [get] call:
 *
 * 1. The most recently opened [RuntimeScope] with a binding for the exact requested
 *    type and qualifier wins.
 * 2. Without a binding, the unique component of the requested type is used.
 *
 * Nothing is cached, so a provider observes later scope opens, rebindings, and closes.
 * After [de.maucon.mauconframework.MauConFramework.stop] the provider no longer
 * exposes component instances.
 *
 * ```kotlin
 * @Injectable
 * class ServerComponent(private val server: Provider<Server>) {
 *     fun start() = server.get()
 * }
 * ```
 *
 * @param T requested value type.
 */
fun interface Provider<T> {
    /**
     * Resolves the current value.
     *
     * @throws UnresolvedDependencyException when no scope binding or unique component exists.
     * @throws AmbiguousDependencyException when several candidates match.
     */
    fun get(): T
}
