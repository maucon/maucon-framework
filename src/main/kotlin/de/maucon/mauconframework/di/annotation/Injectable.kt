package de.maucon.mauconframework.di.annotation

/**
 * Marks a class or `@Configuration` method as an injectable component.
 *
 * [name] is used for `@Qualifier` resolution. Only public methods are discovered;
 * methods outside `@Configuration` and private or protected methods are ignored.
 * Default parameter values are used when no matching component exists.
 */
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class Injectable(
    val name: String = ""
)
