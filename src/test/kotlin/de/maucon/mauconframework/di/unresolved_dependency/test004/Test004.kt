package de.maucon.mauconframework.di.unresolved_dependency.test004

import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.di.annotation.Qualifier

class Test004

@Injectable
class ServiceA(@Qualifier("foo") val serviceB: ServiceB)

@Injectable
class ServiceB
