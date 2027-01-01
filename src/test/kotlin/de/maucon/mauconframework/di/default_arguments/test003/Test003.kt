package de.maucon.mauconframework.di.default_arguments.test003

import de.maucon.mauconframework.di.annotation.Configuration
import de.maucon.mauconframework.di.annotation.Injectable

class Test003

@Configuration
class ConfigurationA {
    @Injectable
    fun serviceA(serviceB: ServiceB = ServiceB()): ServiceA = ServiceA(serviceB)
}

class ServiceA(val serviceB: ServiceB)

class ServiceB
