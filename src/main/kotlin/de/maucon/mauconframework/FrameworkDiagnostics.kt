package de.maucon.mauconframework

import de.maucon.mauconframework.command.CommandHandlerDescriptor
import de.maucon.mauconframework.event.EventSubscriberDescriptor

/**
 * Snapshot of registered command handlers and event subscribers.
 *
 * @property commandHandlers registered command handlers.
 * @property eventSubscribers registered event subscribers.
 */
data class FrameworkDiagnostics(
    val commandHandlers: List<CommandHandlerDescriptor>,
    val eventSubscribers: List<EventSubscriberDescriptor>
)
