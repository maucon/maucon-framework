package de.maucon.mauconframework.di.dual_annotation

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.dual_annotation.test001.ServiceA
import de.maucon.mauconframework.di.dual_annotation.test001.ServiceB
import de.maucon.mauconframework.di.dual_annotation.test001.Test001
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Classes annotated with both Configuration and Injectable")
class DualAnnotationTest : FrameworkTest() {
    @Test
    fun registersDualAnnotatedClassOnce() {
        val components = assertDoesNotThrow { MauConFramework.start(Test001::class.java) }

        assertEquals(1, components.count { it is ServiceA })
        assertEquals(1, components.count { it is ServiceB })
    }
}
