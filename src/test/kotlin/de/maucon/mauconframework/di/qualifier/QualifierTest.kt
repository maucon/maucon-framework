package de.maucon.mauconframework.di.qualifier

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.qualifier.test001.Consumer
import de.maucon.mauconframework.di.qualifier.test001.Test001
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Qualified dependency resolution")
class QualifierTest : FrameworkTest() {
    @Test
    fun resolvesExactNamedComponent() {
        val framework = assertDoesNotThrow { MauConFramework.start(Test001::class.java) }
        val consumer = framework.filterIsInstance<Consumer>().single()

        assertEquals("two", consumer.service.name)
    }
}
