package de.maucon.mauconframework.ordering.event.test001

import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.event.EventSubscriber

object Test001 {
    val order = mutableListOf<Int>()
}

@Injectable
class Subscriber {
    @EventSubscriber(sync = true)
    fun b(event: TestEvent) {
        Test001.order.add(2)
    }

    @EventSubscriber(sync = true)
    fun a(event: TestEvent) {
        Test001.order.add(1)
    }
}

class TestEvent
