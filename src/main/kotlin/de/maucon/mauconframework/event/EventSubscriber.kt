package de.maucon.mauconframework.event

/**
 * Marks a public method as an event subscriber.
 *
 * The method must take exactly one parameter. By default it runs synchronously
 * on the publishing thread. With [async] = true it runs in the publishing
 * coroutine scope instead. Subscriber exceptions are logged, not propagated.
 * Only public methods are discovered.
 *
 * ```kotlin
 * @Injectable
 * class UserListener {
 *     @EventSubscriber
 *     fun on(event: UserCreatedEvent) { ... }
 *
 *     @EventSubscriber(async = true)
 *     fun onAsync(event: UserCreatedEvent) { ... }
 * }
 * ```
 *
 * @property async run in the publishing coroutine scope when true; otherwise on the publishing thread.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class EventSubscriber(
    val async: Boolean = false
)
