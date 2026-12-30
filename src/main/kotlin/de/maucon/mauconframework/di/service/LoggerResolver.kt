package de.maucon.mauconframework.di.service

import de.maucon.mauconframework.di.annotation.Logging
import de.maucon.mauconframework.di.data.DependencyQualifier
import de.maucon.mauconframework.di.exception.InvalidLoggerException
import org.slf4j.Logger
import org.slf4j.LoggerFactory

/**
 * Resolves dependencies marked with [Logging] for both constructor and
 * initializer parameters.
 */
internal object LoggerResolver {
    internal fun resolve(
        loggerType: Class<*>,
        dependency: DependencyQualifier
    ): Logger {
        if (dependency.type != Logger::class.java) {
            throw InvalidLoggerException(
                "Dependency $dependency annotated with @${Logging::class.simpleName} must be of type ${Logger::class.qualifiedName}"
            )
        }

        return LoggerFactory.getLogger(loggerType)
    }
}
