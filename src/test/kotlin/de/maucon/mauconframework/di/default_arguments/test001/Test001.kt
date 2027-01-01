package de.maucon.mauconframework.di.default_arguments.test001

import de.maucon.mauconframework.di.annotation.Injectable

class Test001

@Injectable
class ServiceA(val serviceB: ServiceB = ServiceB())

class ServiceB
