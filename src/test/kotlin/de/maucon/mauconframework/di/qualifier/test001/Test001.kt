package de.maucon.mauconframework.di.qualifier.test001

import de.maucon.mauconframework.di.annotation.Configuration
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.di.annotation.Qualifier

class Test001

@Configuration
class ConfigurationA {
    @Injectable("one")
    fun one(): Service = Service("one")

    @Injectable("two")
    fun two(): Service = Service("two")
}

class Service(val name: String)

@Injectable
class Consumer(@Qualifier("two") val service: Service)
