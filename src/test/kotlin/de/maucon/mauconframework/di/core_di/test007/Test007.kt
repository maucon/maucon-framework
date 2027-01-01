package de.maucon.mauconframework.di.core_di.test007

import de.maucon.mauconframework.di.annotation.Configuration
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.di.annotation.Logging
import org.slf4j.Logger

class Test007

class LoggerNames(
    val configurationLoggerName: String,
    val factoryLoggerName: String
)

@Configuration
class ConfigurationA(
    @Logging private val log: Logger
) {
    @Injectable
    fun loggerNames(
        @Logging factoryLog: Logger
    ): LoggerNames = LoggerNames(log.name, factoryLog.name)
}
