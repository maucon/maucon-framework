package de.maucon.mauconframework.edge_cases.optional_qualifier_default.test001

import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.di.annotation.Qualifier

class Test001

@Injectable
class ServiceB

@Injectable
class ServiceA(@Qualifier("missing") val serviceB: ServiceB = ServiceB())
