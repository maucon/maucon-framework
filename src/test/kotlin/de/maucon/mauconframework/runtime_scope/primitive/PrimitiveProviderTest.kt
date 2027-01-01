package de.maucon.mauconframework.runtime_scope.primitive

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.RuntimeScope
import de.maucon.mauconframework.di.exception.DuplicateBindingException
import de.maucon.mauconframework.runtime_scope.primitive.test001.IntConsumer
import de.maucon.mauconframework.runtime_scope.primitive.test001.PrimitiveConfig
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("Primitive providers and runtime scopes")
class PrimitiveProviderTest : FrameworkTest() {
    @Test
    fun primitiveComponentResolvesThroughProviderAndRuntimeScope() {
        val consumer = MauConFramework.start(
            listOf(PrimitiveConfig::class.java, IntConsumer::class.java)
        ).filterIsInstance<IntConsumer>().single()

        assertEquals(42, consumer.direct)
        assertEquals(42, consumer.providerValue())

        val scope = RuntimeScope.open("primitive")
        scope.bind<Int>(7)
        assertEquals(7, consumer.providerValue())
        assertThrows<DuplicateBindingException> { scope.bind(Int::class, 8) }
        assertTrue(scope.unbind(Int::class))
        assertEquals(42, consumer.providerValue())

        scope.bind(Int::class, 8)
        assertEquals(8, consumer.providerValue())
        assertTrue(scope.unbind(Int::class.java))
        assertEquals(42, consumer.providerValue())

        scope.bind(Int::class.java, 9)
        assertEquals(9, consumer.providerValue())
        assertTrue(scope.unbind<Int>())
        assertFalse(scope.unbind<Int>())
        scope.close()
    }
}
