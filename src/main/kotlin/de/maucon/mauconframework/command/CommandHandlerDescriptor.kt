package de.maucon.mauconframework.command

/**
 * A read-only description of a registered command handler.
 *
 * Used by [CommandBus.describeHandlers] and framework diagnostics.
 */
data class CommandHandlerDescriptor(
    val handlerClassType: Class<*>,
    val handlerMethodName: String,
    val commandType: Class<*>,
    val priority: Int,
    val ignoreCancelled: Boolean
)
