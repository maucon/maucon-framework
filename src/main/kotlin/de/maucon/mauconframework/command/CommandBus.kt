package de.maucon.mauconframework.command

import de.maucon.mauconframework.command.cancellable.Cancellable
import de.maucon.mauconframework.command.exception.CommandExecutionException
import de.maucon.mauconframework.reflection.unwrapInvocationTargetException
import org.slf4j.LoggerFactory
import java.util.concurrent.ConcurrentHashMap

/**
 * Holds registered command handlers and routes commands to them.
 *
 * Handlers are ordered by ascending [CommandHandlerData.priority], then by a
 * stable identifier (handler class name, method name, command type) so that
 * equal-priority order does not depend on scan order. A [Cancellable] command
 * skips handlers with [CommandHandlerData.ignoreCancelled] once it has been
 * cancelled.
 */
object CommandBus {
    private val log = LoggerFactory.getLogger(CommandBus::class.java)
    private val lock = Any()
    private val handlerOrder = compareBy<CommandHandlerData<out Any>>(
        { it.priority },
        { it.handlerClassType.name },
        { it.handlerMethodName },
        { it.commandType.name }
    )

    @Volatile
    private var state = State(emptyList())

    /**
     * Dispatches [command] to every matching handler and returns the same
     * command instance. Handler failures are wrapped in
     * [CommandExecutionException].
     */
    fun <T : Any> dispatch(command: T): T {
        val commandHandlers = state.matching(command::class.java)

        if (command is Cancellable) {
            invokeCancellableCommandHandlers(command, commandHandlers)
        } else {
            commandHandlers.forEach { invokeCommandHandler(it, command) }
        }

        return command
    }

    /** Registers a command handler for future dispatches. */
    fun <T : Any> register(handlerData: CommandHandlerData<T>) {
        val duplicate: Boolean

        synchronized(lock) {
            duplicate = state.handlers.any {
                it.handlerClassType == handlerData.handlerClassType &&
                        it.handlerMethodName == handlerData.handlerMethodName &&
                        it.commandType == handlerData.commandType
            }
            state = State((state.handlers + handlerData).sortedWith(handlerOrder))
        }

        if (duplicate) {
            log.warn(
                "Command handler '{}' of {} for {} is already registered; registering it again",
                handlerData.handlerMethodName,
                handlerData.handlerClassType.name,
                handlerData.commandType.name
            )
        }
    }

    /** Describes all currently registered command handlers. */
    fun describeHandlers(): List<CommandHandlerDescriptor> =
        state.handlers.map {
            CommandHandlerDescriptor(
                handlerClassType = it.handlerClassType,
                handlerMethodName = it.handlerMethodName,
                commandType = it.commandType,
                priority = it.priority,
                ignoreCancelled = it.ignoreCancelled
            )
        }

    internal fun clear() {
        synchronized(lock) {
            state = State(emptyList())
        }
    }

    internal fun snapshot(): List<CommandHandlerData<out Any>> = state.handlers

    internal fun restore(snapshot: List<CommandHandlerData<out Any>>) {
        synchronized(lock) {
            state = State(snapshot.sortedWith(handlerOrder))
        }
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
                e.unwrapInvocationTargetException()
            )
        }
    }

    private class State(val handlers: List<CommandHandlerData<out Any>>) {
        private val matchingHandlers = ConcurrentHashMap<Class<*>, List<CommandHandlerData<out Any>>>()

        fun matching(commandType: Class<*>): List<CommandHandlerData<out Any>> =
            matchingHandlers.computeIfAbsent(commandType) { type ->
                handlers.filter { it.commandType.isAssignableFrom(type) }
            }
    }
}
