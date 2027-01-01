package de.maucon.mauconframework.event.test010

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.event.EventGateway
import de.maucon.mauconframework.event.EventSubscriber
import de.maucon.mauconframework.testutil.FrameworkTest
import de.maucon.mauconframework.testutil.awaitCondition
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("External event coroutine scope")
object ExternalEventScopeTest : FrameworkTest() {
    private val externalScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    var callCounter = AtomicInteger(0)

    @Test
    fun usesExternalAndDefaultScopes() {
        val components = assertDoesNotThrow { MauConFramework.start(ExternalEventScopeTest::class.java) }
        val componentClasses = components.map { it.javaClass }
        assertContains<Class<*>>(componentClasses, EventSub1::class.java)

        repeat(2) { i ->
            EventGateway.publish(TestEvent("launchPublish externalScope Test001 $i"), externalScope)
            awaitCondition(description = "externalScope event ${i + 1}") { callCounter.get() == 2 * i + 1 }

            EventGateway.publish(TestEvent("launchPublish Test001 $i"))
            awaitCondition(description = "defaultScope event ${i + 1}") { callCounter.get() == 2 * i + 2 }
        }

        assertEquals(4, callCounter.get())
    }
}

@Injectable
class EventSub1 {
    @EventSubscriber(async = true)
    fun on(event: TestEvent) {
        ExternalEventScopeTest.callCounter.incrementAndGet()
    }
}

data class TestEvent(val name: String)
