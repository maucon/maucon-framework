package de.maucon.mauconframework.di.factory_logger.test001

import de.maucon.mauconframework.di.annotation.Configuration
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.di.annotation.Logging
import org.slf4j.Logger

class Test001

@Configuration
class ConfigurationA {
    @Injectable
    fun serviceA(@Logging log: Logger): ServiceA = ServiceA(log.name)
}

class ServiceA(val loggerName: String)
