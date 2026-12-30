package de.maucon.mauconframework.initializer.logger.test001

import de.maucon.mauconframework.di.annotation.Configuration
import de.maucon.mauconframework.di.annotation.Logging
import de.maucon.mauconframework.initializer.Initializer
import org.slf4j.Logger

object Test001 {
    var initialized = false
}

@Configuration
class ConfigurationA(
    @Logging private val log: Logger
) {
    @Initializer
    fun init(@Logging initializerLog: Logger) {
        check(log.name == ConfigurationA::class.java.name)
        check(initializerLog.name == ConfigurationA::class.java.name)
        Test001.initialized = true
    }
}
