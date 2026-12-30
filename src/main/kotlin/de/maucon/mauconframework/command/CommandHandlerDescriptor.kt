package de.maucon.mauconframework.command

/** Description of a registered command handler. */
data class CommandHandlerDescriptor(
    val handlerClassType: Class<*>,
    val handlerMethodName: String,
    val commandType: Class<*>,
    val priority: Int,
    val ignoreCancelled: Boolean
)
