package de.maucon.mauconframework.di.exception

/** Thrown when component scanning or class loading fails. */
class ComponentScanException(
    message: String,
    cause: Throwable? = null
) : MauConFrameworkException(message, cause)
