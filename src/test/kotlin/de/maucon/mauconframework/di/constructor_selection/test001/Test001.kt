package de.maucon.mauconframework.di.constructor_selection.test001

import de.maucon.mauconframework.di.annotation.Injectable

class Test001

@Injectable
class ServiceB

@Injectable
class ServiceA @JvmOverloads constructor(
    val serviceB: ServiceB = ServiceB()
)
