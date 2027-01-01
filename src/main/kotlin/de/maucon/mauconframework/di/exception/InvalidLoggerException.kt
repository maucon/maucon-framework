package de.maucon.mauconframework.di.exception

import de.maucon.mauconframework.di.annotation.Logging

/** Thrown when [Logging] is used on a non-logger parameter. */
class InvalidLoggerException(
    message: String,
    cause: Throwable? = null
) : MauConFrameworkException(message, cause)