package de.maucon.mauconframework.di.invalid_logger.test003

import de.maucon.mauconframework.di.annotation.Configuration
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.di.annotation.Logging

class Test003

@Configuration
class ConfigurationA {
    @Injectable
    fun service(@Logging log: String): ServiceA = ServiceA()
}

class ServiceA
