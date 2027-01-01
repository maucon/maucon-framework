package de.maucon.mauconframework.event.test003

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.event.EventGateway
import de.maucon.mauconframework.event.EventSubscriber
import de.maucon.mauconframework.testutil.FrameworkTest
import de.maucon.mauconframework.testutil.awaitCondition
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertContains
import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Polymorphic event delivery")
object PolymorphicEventTest : FrameworkTest() {
    var genericCallCounter = AtomicInteger(0)
    var upperCallCounter = AtomicInteger(0)

    @Test
    fun deliversEventToSupertypeSubscribers() {
        val components = assertDoesNotThrow { MauConFramework.start(PolymorphicEventTest::class.java) }
        val componentClasses = components.map { it.javaClass }
        assertContains<Class<*>>(componentClasses, EventSub1::class.java)
        assertContains<Class<*>>(componentClasses, EventSub2::class.java)

        repeat(3) { i ->
            EventGateway.publish(UpperEvent("test$i"))
            awaitCondition(description = "upper event ${i + 1}") {
                upperCallCounter.get() == i + 1 && genericCallCounter.get() == 2 * i + 1
            }

            EventGateway.publish(GenericEvent())
            awaitCondition(description = "generic event ${i + 1}") {
                genericCallCounter.get() == 2 * i + 2
            }
        }

        assertEquals(6, genericCallCounter.get())
        assertEquals(3, upperCallCounter.get())
    }
}

@Injectable
class EventSub1 {
    @EventSubscriber
    fun on(event: UpperEvent) {
        PolymorphicEventTest.upperCallCounter.incrementAndGet()
    }
}

@Injectable
class EventSub2 {
    @EventSubscriber
    fun on(event: GenericEvent) {
        PolymorphicEventTest.genericCallCounter.incrementAndGet()
    }
}

open class GenericEvent
data class UpperEvent(val name: String) : GenericEvent()
