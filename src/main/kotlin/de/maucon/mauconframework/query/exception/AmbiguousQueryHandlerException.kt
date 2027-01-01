package de.maucon.mauconframework.query.exception

import de.maucon.mauconframework.di.exception.MauConFrameworkException

class AmbiguousQueryHandlerException(
    message: String,
    cause: Throwable? = null
) : MauConFrameworkException(message, cause)
