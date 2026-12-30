package de.maucon.mauconframework.edge_cases.optional_qualifier_default

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.edge_cases.optional_qualifier_default.test001.ServiceA
import de.maucon.mauconframework.edge_cases.optional_qualifier_default.test001.ServiceB
import de.maucon.mauconframework.edge_cases.optional_qualifier_default.test001.Test001
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertNotSame
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Optional dependency with unmatched qualifier")
class OptionalQualifierDefaultTest : FrameworkTest() {
    @Test
    fun usesDefaultWhenQualifiedDependencyDoesNotMatch() {
        val components = assertDoesNotThrow { MauConFramework.start(Test001::class.java) }
        val serviceA = components.filterIsInstance<ServiceA>().single()
        val serviceB = components.filterIsInstance<ServiceB>().single()

        assertNotSame(serviceB, serviceA.serviceB)
    }
}
