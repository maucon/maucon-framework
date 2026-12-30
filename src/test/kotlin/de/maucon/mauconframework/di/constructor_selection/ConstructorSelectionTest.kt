package de.maucon.mauconframework.di.constructor_selection

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.constructor_selection.test001.ServiceA
import de.maucon.mauconframework.di.constructor_selection.test001.ServiceB
import de.maucon.mauconframework.di.constructor_selection.test001.Test001
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertSame
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Constructor selection")
class ConstructorSelectionTest : FrameworkTest() {
    @Test
    fun prefersPrimaryConstructor() {
        val components = assertDoesNotThrow { MauConFramework.start(Test001::class.java) }
        val serviceA = components.filterIsInstance<ServiceA>().single()
        val serviceB = components.filterIsInstance<ServiceB>().single()

        assertSame(serviceB, serviceA.serviceB)
    }
}
