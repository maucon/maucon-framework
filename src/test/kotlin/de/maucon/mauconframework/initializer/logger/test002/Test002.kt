package de.maucon.mauconframework.initializer.logger.test002

import de.maucon.mauconframework.di.annotation.Configuration
import de.maucon.mauconframework.di.annotation.Logging
import de.maucon.mauconframework.initializer.Initializer

class Test002

@Configuration
class ConfigurationA {
    @Initializer
    fun init(@Logging value: ConfigurationA) {
    }
}
