package de.maucon.mauconframework.command

import de.maucon.mauconframework.command.cancellable.Cancellable
import de.maucon.mauconframework.command.exception.CommandExecutionException
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Holds registered command handlers and routes commands to them.
 *
 * Handlers are ordered by ascending [CommandHandlerData.priority]. A
 * [Cancellable] command skips handlers with
 * [CommandHandlerData.ignoreCancelled] once it has been cancelled.
 */
class CommandBus internal constructor() {
    private val handlers = CopyOnWriteArrayList<CommandHandlerData<out Any>>()

    /**
     * Dispatches [command] to every matching handler and returns the same
     * command instance. Handler failures are wrapped in
     * [CommandExecutionException].
     */
    fun <T : Any> dispatch(command: T): T {
        val commandHandlers = handlers
            .filter { it.commandType.isAssignableFrom(command::class.java) }
            .sortedBy { it.priority }

        if (command is Cancellable) {
            invokeCancellableCommandHandlers(command, commandHandlers)
        } else {
            commandHandlers.forEach { invokeCommandHandler(it, command) }
        }

        return command
    }

    /** Registers a command handler for future dispatches. */
    fun <T : Any> register(handlerData: CommandHandlerData<T>) {
        handlers.add(handlerData)
    }

    internal fun clear() {
        handlers.clear()
    }

    private fun <T : Cancellable> invokeCancellableCommandHandlers(
        command: T,
        commandHandlers: List<CommandHandlerData<out Any>>
    ) {
        var isCancelled = command.isCancelled()

        for (handler in commandHandlers) {
            if (isCancelled && handler.ignoreCancelled) continue

            invokeCommandHandler(handler, command)
            isCancelled = command.isCancelled()
        }
    }

    private fun <T : Any> invokeCommandHandler(
        handler: CommandHandlerData<out Any>,
        command: T
    ) {
        try {
            @Suppress("UNCHECKED_CAST")
            (handler as CommandHandlerData<T>).invoke(command)
        } catch (e: Exception) {
            throw CommandExecutionException(
                "Got exception in command handler '${handler.handlerMethodName}(${handler.commandType})' of ${handler.handlerClassType.simpleName} (${handler.handlerClassType})",
                e.cause ?: e
            )
        }
    }
}
