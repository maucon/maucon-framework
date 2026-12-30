package de.maucon.mauconframework.reflection

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method

/**
 * Invokes a public method on a bound target instance.
 *
 * A [MethodHandle] is prepared once and reused if the JVM allows it. Reflection
 * is retained only as a fallback for methods that cannot be unreflected.
 * Reflective invocation wrappers are unwrapped so callers consistently see the
 * exception thrown by the method itself.
 */
internal class ReflectiveInvoker(method: Method, target: Any) {
    private val method = method
    private val target = target
    private val methodHandle: MethodHandle? = try {
        method.isAccessible = true
        MethodHandles.lookup().unreflect(method).bindTo(target)
    } catch (_: Exception) {
        null
    }

    fun invoke(arguments: Array<Any?>): Any? =
        if (methodHandle != null) {
            methodHandle.invokeWithArguments(*arguments)
        } else {
            try {
                method.invoke(target, *arguments)
            } catch (e: InvocationTargetException) {
                throw e.targetException
            }
        }
}

internal fun Throwable.unwrapInvocationTargetException(): Throwable =
    if (this is InvocationTargetException) targetException else this
