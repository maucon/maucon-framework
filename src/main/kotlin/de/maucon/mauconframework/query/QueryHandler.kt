package de.maucon.mauconframework.query

/**
 * Marks a public method as a query handler.
 *
 * The method must take exactly one parameter implementing [Query] whose type has no generic
 * parameters, and must return a value matching the query's result type. Methods returning `Unit`
 * and generic query parameter types are rejected during registration because dispatch matches
 * erased classes. Lower [priority] values run first. Only public methods are discovered.
 *
 * ```kotlin
 * @Injectable
 * class FindUserHandler {
 *     @QueryHandler(priority = 1)
 *     fun handle(query: FindUserQuery): User = ...
 * }
 * ```
 *
 * @property priority execution order; lower values run first.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class QueryHandler(
    val priority: Int = Int.MAX_VALUE
)
