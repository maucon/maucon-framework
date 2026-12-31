package de.maucon.mauconframework.command

/**
 * Description of a registered command handler.
 *
 * @property handlerClassType component class that owns the handler.
 * @property handlerMethodName handler method name.
 * @property commandType handled command type.
 * @property priority execution priority.
 * @property ignoreCancelled whether cancelled commands are skipped.
 */
data class CommandHandlerDescriptor(
    val handlerClassType: Class<*>,
    val handlerMethodName: String,
    val commandType: Class<*>,
    val priority: Int,
    val ignoreCancelled: Boolean
)
