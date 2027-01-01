package de.maucon.mauconframework.di.default_arguments.test006

import de.maucon.mauconframework.di.annotation.Injectable

class Test006

@Injectable
class ServiceA {
    val serviceB: ServiceB

    constructor(serviceB: ServiceB = ServiceB()) {
        this.serviceB = serviceB
    }
}

class ServiceB
