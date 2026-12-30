package de.maucon.mauconframework.event.test006

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.event.EventSubscriber
import de.maucon.mauconframework.event.exception.InvalidEventSubscriberParameterSizeException
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertContains
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("Event subscriber without parameters")
object EventSubscriberMissingParameterTest : FrameworkTest() {
    @Test
    fun failsForSubscriberWithoutParameters() {
        val exception = assertThrows<InvalidEventSubscriberParameterSizeException> {
            MauConFramework.start(EventSubscriberMissingParameterTest::class.java)
        }

        assertContains(exception.message!!, "Event subscriber")
    }
}

@Injectable
class EventSub1 {
    @EventSubscriber
    fun on() {
    }
}
