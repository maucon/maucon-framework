package de.maucon.mauconframework.di.default_arguments.test004

import de.maucon.mauconframework.di.annotation.Configuration
import de.maucon.mauconframework.di.annotation.Injectable

class Test004

@Injectable
class ServiceB

@Configuration
class ConfigurationA {
    @Injectable
    fun serviceA(serviceB: ServiceB = ServiceB()): ServiceA = ServiceA(serviceB)
}

class ServiceA(val serviceB: ServiceB)
