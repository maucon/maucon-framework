package de.maucon.mauconframework.command

import de.maucon.mauconframework.command.exception.CommandExecutionException

/**
 * Dispatches commands through [CommandBus].
 *
 * ```kotlin
 * CommandGateway.apply(CreateUserCommand("42"))
 * ```
 */
object CommandGateway {
    /**
     * Dispatches [command] and returns the same instance.
     *
     * @param command command to dispatch.
     * @return the same command instance.
     * @throws CommandExecutionException if a handler fails.
     */
    fun <T : Any> apply(command: T): T {
        return CommandBus.dispatch(command)
    }
}