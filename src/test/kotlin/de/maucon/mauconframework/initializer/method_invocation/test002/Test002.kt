package de.maucon.mauconframework.initializer.method_invocation.test002

import de.maucon.mauconframework.di.annotation.Configuration
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.initializer.Initializer

class Test002

@Configuration
class ConfigurationA(
    val serviceA: ServiceA
) {
    @Initializer
    fun init(serviceA: ServiceA, configurationA: ConfigurationA) {
    }
}

@Injectable
class ServiceA {
    @Initializer
    fun init(configurationA: ConfigurationA) {
    }
}
