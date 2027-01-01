package de.maucon.mauconframework.di.annotation

/**
 * Marks a class or `@Configuration` method as an injectable component.
 *
 * [name] is used for `@Qualifier` resolution and is matched case-insensitively.
 * Only public methods are discovered; methods outside `@Configuration` and private
 * or protected methods are ignored. Constructor and `@Injectable` factory method
 * default parameter values are used when no matching component exists.
 *
 * ```kotlin
 * @Injectable
 * class UserService(val repository: UserRepository)
 * ```
 *
 * @property name optional name used for `@Qualifier` resolution.
 */
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class Injectable(
    val name: String = ""
)
