package de.maucon.mauconframework.command

/**
 * Marks a public method as a command handler.
 *
 * The method must take exactly one parameter. Lower [priority] values run first.
 * Handlers with [ignoreCancelled] are skipped for cancelled commands.
 * Only public methods are discovered.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class CommandHandler(
    val priority: Int = Int.MAX_VALUE,
    val ignoreCancelled: Boolean = false
)
