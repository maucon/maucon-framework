package de.maucon.mauconframework.di.cylic_dependency

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.cylic_dependency.test002.Test002
import de.maucon.mauconframework.di.exception.CyclicDependencyException
import de.maucon.mauconframework.di.exception.ResolveComponentException
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("Cyclic dependency detection")
class CyclicDependencyExceptionTest : FrameworkTest() {
    @Test
    fun detectsCyclicDependencies() {
        val exception = assertThrows<ResolveComponentException> { MauConFramework.start(Test002::class.java) }
        assertEquals(CyclicDependencyException::class, exception.cause!!::class)
    }
}
