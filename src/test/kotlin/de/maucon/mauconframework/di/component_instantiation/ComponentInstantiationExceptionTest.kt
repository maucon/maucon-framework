package de.maucon.mauconframework.di.component_instantiation

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.component_instantiation.test001.Test001
import de.maucon.mauconframework.di.component_instantiation.test002.Test002
import de.maucon.mauconframework.di.exception.ComponentInstantiationException
import de.maucon.mauconframework.di.exception.ResolveComponentException
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("Component instantiation failures")
class ComponentInstantiationExceptionTest : FrameworkTest() {
    @Test
    fun failsWhenFactoryMethodThrows() {
        val exception = assertThrows<ResolveComponentException> { MauConFramework.start(Test001::class.java) }
        assertEquals(ComponentInstantiationException::class, exception.cause!!::class)
    }

    @Test
    fun failsWhenConstructorThrows() {
        val exception = assertThrows<ResolveComponentException> { MauConFramework.start(Test002::class.java) }
        assertEquals(ComponentInstantiationException::class, exception.cause!!::class)
    }
}
