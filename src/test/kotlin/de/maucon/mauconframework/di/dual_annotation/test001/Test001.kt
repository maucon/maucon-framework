package de.maucon.mauconframework.di.dual_annotation.test001

import de.maucon.mauconframework.di.annotation.Configuration
import de.maucon.mauconframework.di.annotation.Injectable

class Test001

@Configuration
@Injectable("serviceA")
class ServiceA {
    @Injectable
    fun serviceB(): ServiceB = ServiceB()
}

class ServiceB

@Injectable
class Consumer(val serviceA: ServiceA)
