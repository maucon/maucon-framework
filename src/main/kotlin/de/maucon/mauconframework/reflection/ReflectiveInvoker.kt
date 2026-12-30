package de.maucon.mauconframework.reflection

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method

/** Invokes a method, using a [MethodHandle] when possible. */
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
