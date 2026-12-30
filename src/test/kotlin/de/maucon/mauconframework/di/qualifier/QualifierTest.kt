package de.maucon.mauconframework.di.qualifier

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.qualifier.test001.Consumer
import de.maucon.mauconframework.di.qualifier.test001.Test001
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import kotlin.test.assertEquals

@DisplayName("Qualified dependency resolution")
class QualifierTest {
    @Test
    fun test001() {
        val framework = assertDoesNotThrow { MauConFramework.start(Test001::class.java) }
        val consumer = framework.filterIsInstance<Consumer>().single()

        assertEquals("two", consumer.service.name)
    }
}
