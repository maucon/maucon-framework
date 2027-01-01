package de.maucon.mauconframework

import de.maucon.mauconframework.command.CommandHandlerDescriptor
import de.maucon.mauconframework.event.EventSubscriberDescriptor
import de.maucon.mauconframework.query.QueryHandlerDescriptor

/**
 * Snapshot of registered command handlers, event subscribers, and query handlers.
 *
 * @property commandHandlers registered command handlers.
 * @property eventSubscribers registered event subscribers.
 * @property queryHandlers registered query handlers.
 */
data class FrameworkDiagnostics(
    val commandHandlers: List<CommandHandlerDescriptor>,
    val eventSubscribers: List<EventSubscriberDescriptor>,
    val queryHandlers: List<QueryHandlerDescriptor> = emptyList()
)
