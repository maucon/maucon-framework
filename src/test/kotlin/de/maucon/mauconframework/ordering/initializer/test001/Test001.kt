package de.maucon.mauconframework.ordering.initializer.test001

import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.initializer.Initializer

object Test001 {
    val order = mutableListOf<Int>()
}

@Injectable
class Component {
    @Initializer(priority = 1)
    fun b() {
        Test001.order.add(2)
    }

    @Initializer(priority = 1)
    fun a() {
        Test001.order.add(1)
    }
}
