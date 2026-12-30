package de.maucon.mauconframework

import de.maucon.mauconframework.command.CommandHandlerDescriptor
import de.maucon.mauconframework.event.EventSubscriberDescriptor

/**
 * Snapshot of the framework's global registrations.
 *
 * Use [MauConFramework.diagnostics] to obtain the current state.
 */
data class FrameworkDiagnostics(
    val commandHandlers: List<CommandHandlerDescriptor>,
    val eventSubscribers: List<EventSubscriberDescriptor>
)
