package de.maucon.mauconframework.edge_cases.optional_ambiguity.test001

import de.maucon.mauconframework.di.annotation.Configuration
import de.maucon.mauconframework.di.annotation.Injectable

class Test001

@Configuration
class ConfigurationA {
    @Injectable("one")
    fun one(): ServiceB = ServiceB("one")

    @Injectable("two")
    fun two(): ServiceB = ServiceB("two")
}

@Injectable
class ServiceA(val serviceB: ServiceB = ServiceB("default"))

class ServiceB(val name: String)
