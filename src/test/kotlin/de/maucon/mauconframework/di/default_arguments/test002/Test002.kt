package de.maucon.mauconframework.di.default_arguments.test002

import de.maucon.mauconframework.di.annotation.Injectable

class Test002

@Injectable
class ServiceA(val serviceB: ServiceB = ServiceB())

@Injectable
class ServiceB
