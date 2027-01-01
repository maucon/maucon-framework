package de.maucon.mauconframework.initializer.method_invocation

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.initializer.exception.InitializeMethodInvocationException
import de.maucon.mauconframework.initializer.method_invocation.test001.Test001
import de.maucon.mauconframework.initializer.method_invocation.test002.ConfigurationA
import de.maucon.mauconframework.initializer.method_invocation.test002.ServiceA
import de.maucon.mauconframework.initializer.method_invocation.test002.Test002
import de.maucon.mauconframework.initializer.method_invocation.test003.Service1
import de.maucon.mauconframework.initializer.method_invocation.test003.Service2
import de.maucon.mauconframework.initializer.method_invocation.test003.Service3
import de.maucon.mauconframework.initializer.method_invocation.test003.Service4
import de.maucon.mauconframework.initializer.method_invocation.test003.Service5
import de.maucon.mauconframework.initializer.method_invocation.test003.Test003
import de.maucon.mauconframework.initializer.method_invocation.test004.SuperConfiguration
import de.maucon.mauconframework.initializer.method_invocation.test004.Test004
import de.maucon.mauconframework.initializer.method_invocation.test005.ServiceA as Test005ServiceA
import de.maucon.mauconframework.initializer.method_invocation.test005.SuperConfiguration as Test005SuperConfiguration
import de.maucon.mauconframework.initializer.method_invocation.test005.Test005
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows

@DisplayName("Initializer invocation and ordering")
class InitializerMethodInvocationTest : FrameworkTest() {
    @Test
    fun wrapsInitializerFailureWithOriginalCause() {
        val exception = assertThrows<InitializeMethodInvocationException> { MauConFramework.start(Test001::class.java) }
        assertEquals(IllegalStateException::class, exception.cause!!::class)
    }

    @Test
    fun initializesConfigurationWithDependencies() {
        val components = assertDoesNotThrow { MauConFramework.start(Test002::class.java) }
        val componentClasses = components.map { it.javaClass }

        assertContains<Class<*>>(componentClasses, ConfigurationA::class.java)
        assertContains<Class<*>>(componentClasses, ServiceA::class.java)
    }

    @Test
    fun runsInitializersInPriorityOrder() {
        val components = assertDoesNotThrow { MauConFramework.start(Test003::class.java) }
        val componentClasses = components.map { it.javaClass }

        assertContains<Class<*>>(componentClasses, Service1::class.java)
        assertContains<Class<*>>(componentClasses, Service2::class.java)
        assertContains<Class<*>>(componentClasses, Service3::class.java)
        assertContains<Class<*>>(componentClasses, Service4::class.java)
        assertContains<Class<*>>(componentClasses, Service5::class.java)

        assertEquals(listOf(5, 4, 3, 2, 1), Test003.invocationOrder)
    }

    @Test
    fun runsInheritedConfigurationInitializer() {
        val components = assertDoesNotThrow { MauConFramework.start(Test004::class.java) }
        val componentClasses = components.map { it.javaClass }

        assertContains<Class<*>>(componentClasses, SuperConfiguration::class.java)
        assertTrue(Test004.subConfigInvocation)
    }

    @Test
    fun injectsDependenciesIntoInheritedInitializer() {
        val components = assertDoesNotThrow { MauConFramework.start(Test005::class.java) }
        val componentClasses = components.map { it.javaClass }

        assertContains<Class<*>>(componentClasses, Test005SuperConfiguration::class.java)
        assertContains<Class<*>>(componentClasses, Test005ServiceA::class.java)
        assertTrue(Test005.subConfigInvocation)
    }
}
