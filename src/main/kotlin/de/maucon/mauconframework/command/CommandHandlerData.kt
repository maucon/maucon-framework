package de.maucon.mauconframework.command

/**
 * Registered command handler metadata.
 *
 * @property handlerClassType component class that owns the handler.
 * @property handlerMethodName handler method name.
 * @property commandType handled command type.
 * @property priority execution priority.
 * @property ignoreCancelled whether cancelled commands are skipped.
 * @property handler handler invocation.
 */
data class CommandHandlerData<T>(
    val handlerClassType: Class<*>,
    val handlerMethodName: String,
    val commandType: Class<T>,
    val priority: Int,
    val ignoreCancelled: Boolean,
    val handler: (T) -> Unit
) {
    fun invoke(data: T) = handler(data)
}