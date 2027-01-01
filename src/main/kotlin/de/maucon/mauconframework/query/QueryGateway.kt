package de.maucon.mauconframework.query

import de.maucon.mauconframework.query.exception.AmbiguousQueryHandlerException
import de.maucon.mauconframework.query.exception.QueryExecutionException
import de.maucon.mauconframework.query.exception.QueryHandlerNotFoundException

/**
 * Dispatches queries through [QueryBus].
 *
 * Queries are the result-returning handler path; commands remain side-effect-only.
 *
 * ```kotlin
 * val user = QueryGateway.query(FindUserQuery("42"))
 * ```
 */
object QueryGateway {
    /**
     * Dispatches [query] to exactly one handler.
     *
     * @param query query to dispatch.
     * @return the handler result.
     * @throws QueryHandlerNotFoundException if no handler is registered.
     * @throws AmbiguousQueryHandlerException if more than one handler is registered.
     * @throws QueryExecutionException if the handler fails.
     */
    fun <R> query(query: Query<R>): R = QueryBus.query(query)

    /**
     * Dispatches [query] to all matching handlers in priority order.
     *
     * @param query query to dispatch.
     * @return results in handler order; empty when no handler is registered.
     * @throws QueryExecutionException if a handler fails.
     */
    fun <R> all(query: Query<R>): List<R> = QueryBus.all(query)

    /**
     * Returns the first non-null result from matching handlers in priority order.
     *
     * @param query query to dispatch.
     * @return the first non-null result, or `null` when no handler returns a value.
     * @throws QueryExecutionException if a handler fails.
     */
    fun <R> firstNotNull(query: Query<R>): R? = QueryBus.firstNotNull(query)

    /**
     * Invokes all matching handlers in priority order and reduces their results.
     *
     * @param query query to dispatch.
     * @param accumulator combines the accumulated result with the next result.
     * @return the reduced result.
     * @throws QueryHandlerNotFoundException if no handler is registered.
     * @throws QueryExecutionException if a handler fails.
     */
    fun <R> reduce(query: Query<R>, accumulator: (R, R) -> R): R =
        QueryBus.reduce(query, accumulator)
}
