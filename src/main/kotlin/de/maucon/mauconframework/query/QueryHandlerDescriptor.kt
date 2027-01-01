package de.maucon.mauconframework.query

/**
 * Description of a registered query handler.
 *
 * @property handlerClassType component class that owns the handler.
 * @property handlerMethodName handler method name.
 * @property queryType handled query type.
 * @property resultType declared handler result type.
 * @property priority execution priority.
 */
data class QueryHandlerDescriptor(
    val handlerClassType: Class<*>,
    val handlerMethodName: String,
    val queryType: Class<*>,
    val resultType: Class<*>,
    val priority: Int
)
