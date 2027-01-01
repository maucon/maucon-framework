package de.maucon.mauconframework.di.exception

/** Thrown when an injected [de.maucon.mauconframework.di.Provider] has no concrete value type. */
class InvalidProviderTypeException(
    message: String,
    cause: Throwable? = null
) : MauConFrameworkException(message, cause)
