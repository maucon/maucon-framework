package de.maucon.mauconframework.command

/**
 * Marks a public method as a command handler.
 *
 * The method must take exactly one parameter. Command handlers perform side effects and
 * return `Unit`; use the query API for result-returning handlers. Lower [priority] values
 * run first. Handlers with [ignoreCancelled] are skipped for cancelled commands.
 * Only public methods are discovered.
 *
 * ```kotlin
 * @Injectable
 * class CreateUserHandler {
 *     @CommandHandler(priority = 1)
 *     fun handle(command: CreateUserCommand) { ... }
 * }
 * ```
 *
 * @property priority execution order; lower values run first.
 * @property ignoreCancelled skip this handler for cancelled commands.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class CommandHandler(
    val priority: Int = Int.MAX_VALUE,
    val ignoreCancelled: Boolean = false
)
