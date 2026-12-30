package de.maucon.mauconframework.di.default_arguments.test005

import de.maucon.mauconframework.di.annotation.Injectable

class Test005

@Injectable
class ServiceA(
    val count: Int = 42,
    val label: String = "default"
)
