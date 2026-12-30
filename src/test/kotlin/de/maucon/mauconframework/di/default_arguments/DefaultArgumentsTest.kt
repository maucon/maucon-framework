package de.maucon.mauconframework.di.default_arguments

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.default_arguments.test001.ServiceA
import de.maucon.mauconframework.di.default_arguments.test001.Test001
import de.maucon.mauconframework.di.default_arguments.test002.Test002
import de.maucon.mauconframework.di.default_arguments.test003.Test003
import de.maucon.mauconframework.di.default_arguments.test004.ServiceB
import de.maucon.mauconframework.di.default_arguments.test004.Test004
import de.maucon.mauconframework.di.default_arguments.test005.Test005
import de.maucon.mauconframework.di.default_arguments.test006.ServiceA as SecondaryServiceA
import de.maucon.mauconframework.di.default_arguments.test006.Test006
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Kotlin default arguments")
class DefaultArgumentsTest : FrameworkTest() {
    @Test
    fun usesConstructorDefaultWhenDependencyMissing() {
        val framework = assertDoesNotThrow { MauConFramework.start(Test001::class.java) }
        val serviceA = framework.filterIsInstance<ServiceA>().single()

        assertNotNull(serviceA.serviceB)
    }

    @Test
    fun injectsComponentInsteadOfConstructorDefault() {
        val framework = assertDoesNotThrow { MauConFramework.start(Test002::class.java) }
        val serviceA = framework.filterIsInstance<de.maucon.mauconframework.di.default_arguments.test002.ServiceA>().single()
        val serviceB = framework.filterIsInstance<de.maucon.mauconframework.di.default_arguments.test002.ServiceB>().single()

        assertSame(serviceB, serviceA.serviceB)
    }

    @Test
    fun usesFactoryMethodDefaultWhenDependencyMissing() {
        val framework = assertDoesNotThrow { MauConFramework.start(Test003::class.java) }
        val serviceA = framework.filterIsInstance<de.maucon.mauconframework.di.default_arguments.test003.ServiceA>().single()

        assertNotNull(serviceA.serviceB)
    }

    @Test
    fun injectsComponentInsteadOfFactoryMethodDefault() {
        val framework = assertDoesNotThrow { MauConFramework.start(Test004::class.java) }
        val serviceA = framework.filterIsInstance<de.maucon.mauconframework.di.default_arguments.test004.ServiceA>().single()
        val serviceB = framework.filterIsInstance<ServiceB>().single()

        assertSame(serviceB, serviceA.serviceB)
    }

    @Test
    fun usesPrimitiveAndStringDefaults() {
        val framework = assertDoesNotThrow { MauConFramework.start(Test005::class.java) }
        val serviceA = framework.filterIsInstance<de.maucon.mauconframework.di.default_arguments.test005.ServiceA>().single()

        assertEquals(42, serviceA.count)
        assertEquals("default", serviceA.label)
        assertTrue(framework.filterIsInstance<Int>().isEmpty())
        assertTrue(framework.filterIsInstance<String>().isEmpty())
    }

    @Test
    fun usesSecondaryConstructorDefault() {
        val framework = assertDoesNotThrow { MauConFramework.start(Test006::class.java) }
        val serviceA = framework.filterIsInstance<SecondaryServiceA>().single()

        assertNotNull(serviceA.serviceB)
    }
}
