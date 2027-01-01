package de.maucon.mauconframework.query

import de.maucon.mauconframework.query.exception.AmbiguousQueryHandlerException
import de.maucon.mauconframework.query.exception.QueryExecutionException
import de.maucon.mauconframework.query.exception.QueryHandlerNotFoundException
import de.maucon.mauconframework.reflection.unwrapInvocationTargetException
import org.slf4j.LoggerFactory
import java.util.concurrent.ConcurrentHashMap

/**
 * Holds registered query handlers and dispatches queries to them.
 *
 * Handlers run synchronously by ascending priority, then by handler class and method name.
 */
object QueryBus {
    private val log = LoggerFactory.getLogger(QueryBus::class.java)
    private val lock = Any()
    private val handlerOrder = compareBy<QueryHandlerData<*, *>>(
        { it.priority },
        { it.handlerClassType.name },
        { it.handlerMethodName },
        { it.queryType.name }
    )

    @Volatile
    private var state = State(emptyList())

    /**
     * Dispatches [query] to exactly one matching handler.
     *
     * @param query query to dispatch.
     * @return the handler result.
     * @throws QueryHandlerNotFoundException if no handler is registered.
     * @throws AmbiguousQueryHandlerException if more than one handler is registered.
     * @throws QueryExecutionException if the handler fails.
     */
    fun <R> query(query: Query<R>): R {
        val handlers = state.matching(query::class.java)
        if (handlers.isEmpty()) throw noHandler(query)
        if (handlers.size > 1) throw AmbiguousQueryHandlerException(
            "Expected exactly one query handler for ${query::class.java.name}, but found ${handlers.size}: " +
                handlers.joinToString { "${it.handlerClassType.name}.${it.handlerMethodName}" }
        )

        return invoke(handlers.single(), query)
    }

    /**
     * Dispatches [query] to every matching handler and returns their results in order.
     *
     * @param query query to dispatch.
     * @return handler results; empty when no handler is registered.
     * @throws QueryExecutionException if a handler fails.
     */
    fun <R> all(query: Query<R>): List<R> =
        state.matching(query::class.java).map { invoke(it, query) }

    /**
     * Returns the first non-null result from matching handlers in priority order.
     *
     * @param query query to dispatch.
     * @return the first non-null result, or `null` when no handler returns a value.
     * @throws QueryExecutionException if a handler fails.
     */
    fun <R> firstNotNull(query: Query<R>): R? {
        for (handler in state.matching(query::class.java)) {
            val result: R = invoke(handler, query)
            if (result != null) return result
        }
        return null
    }

    /**
     * Invokes all matching handlers in priority order and reduces their results.
     *
     * @param query query to dispatch.
     * @param accumulator combines the accumulated result with the next result.
     * @return the reduced result.
     * @throws QueryHandlerNotFoundException if no handler is registered.
     * @throws QueryExecutionException if a handler fails.
     */
    fun <R> reduce(query: Query<R>, accumulator: (R, R) -> R): R {
        val results = all(query)
        if (results.isEmpty()) throw noHandler(query)
        return results.reduce(accumulator)
    }

    /**
     * Registers a handler. Duplicate registrations are logged.
     *
     * @param handlerData handler to register.
     */
    fun <T, R> register(handlerData: QueryHandlerData<T, R>) {
        val duplicate: Boolean

        synchronized(lock) {
            duplicate = state.handlers.any {
                it.handlerClassType == handlerData.handlerClassType &&
                    it.handlerMethodName == handlerData.handlerMethodName &&
                    it.queryType == handlerData.queryType
            }
            state = State((state.handlers + handlerData).sortedWith(handlerOrder))
        }

        if (duplicate) {
            log.warn(
                "Query handler '{}' of {} for {} is already registered; registering it again",
                handlerData.handlerMethodName,
                handlerData.handlerClassType.name,
                handlerData.queryType.name
            )
        }
    }

    /**
     * Returns descriptors for registered handlers.
     *
     * @return registered handler descriptors.
     */
    fun describeHandlers(): List<QueryHandlerDescriptor> =
        state.handlers.map {
            QueryHandlerDescriptor(
                handlerClassType = it.handlerClassType,
                handlerMethodName = it.handlerMethodName,
                queryType = it.queryType,
                resultType = it.resultType,
                priority = it.priority
            )
        }

    internal fun clear() {
        synchronized(lock) {
            state = State(emptyList())
        }
    }

    internal fun snapshot(): List<QueryHandlerData<*, *>> = state.handlers

    internal fun restore(snapshot: List<QueryHandlerData<*, *>>) {
        synchronized(lock) {
            state = State(snapshot.sortedWith(handlerOrder))
        }
    }

    private fun noHandler(query: Query<*>): QueryHandlerNotFoundException =
        QueryHandlerNotFoundException("No query handler registered for ${query::class.java.name}")

    private fun <R> invoke(handler: QueryHandlerData<*, *>, query: Any): R {
        try {
            @Suppress("UNCHECKED_CAST")
            return (handler as QueryHandlerData<Any, R>).invoke(query)
        } catch (e: Exception) {
            throw QueryExecutionException(
                "Got exception in query handler '${handler.handlerMethodName}(${handler.queryType.name})' of " +
                    "${handler.handlerClassType.simpleName} (${handler.handlerClassType})",
                e.unwrapInvocationTargetException()
            )
        }
    }

    private class State(val handlers: List<QueryHandlerData<*, *>>) {
        private val matchingHandlers = ConcurrentHashMap<Class<*>, List<QueryHandlerData<*, *>>>()

        fun matching(queryType: Class<*>): List<QueryHandlerData<*, *>> =
            matchingHandlers.computeIfAbsent(queryType) { type ->
                handlers.filter { it.queryType.isAssignableFrom(type) }
            }
    }
}
