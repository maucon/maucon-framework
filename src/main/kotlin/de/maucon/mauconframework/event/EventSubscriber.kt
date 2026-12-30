package de.maucon.mauconframework.event

/**
 * Marks a public method as an event subscriber.
 *
 * The method must take exactly one parameter. With [sync] = true it runs on the
 * publishing thread; otherwise it runs in the publishing coroutine scope.
 * Subscriber exceptions are logged, not propagated. Only public methods are
 * discovered.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class EventSubscriber(
    val sync: Boolean = false
)
