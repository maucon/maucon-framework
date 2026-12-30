package de.maucon.mauconframework.command

import de.maucon.mauconframework.command.exception.CommandExecutionException

/** Dispatches commands through [CommandBus]. */
object CommandGateway {
    /**
     * Dispatches [command] and returns the same instance.
     *
     * @throws CommandExecutionException if a handler fails.
     */
    fun <T : Any> apply(command: T): T {
        return CommandBus.dispatch(command)
    }
}