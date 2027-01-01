package de.maucon.mauconframework.query

/**
 * Registered query handler metadata.
 *
 * @property handlerClassType component class that owns the handler.
 * @property handlerMethodName handler method name.
 * @property queryType handled query type.
 * @property resultType declared handler result type.
 * @property priority execution priority.
 * @property handler handler invocation.
 */
data class QueryHandlerData<T, R>(
    val handlerClassType: Class<*>,
    val handlerMethodName: String,
    val queryType: Class<T>,
    val resultType: Class<*>,
    val priority: Int,
    val handler: (T) -> R
) {
    fun invoke(query: T): R = handler(query)
}
