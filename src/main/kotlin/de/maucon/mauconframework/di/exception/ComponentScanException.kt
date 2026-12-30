package de.maucon.mauconframework.di.exception

/**
 * Thrown when the framework cannot scan a package or load the discovered
 * component classes.
 */
class ComponentScanException(
    message: String,
    cause: Throwable? = null
) : MauConFrameworkException(message, cause)
