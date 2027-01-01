package de.maucon.mauconframework.query.test001

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.query.Query
import de.maucon.mauconframework.query.QueryGateway
import de.maucon.mauconframework.query.QueryHandler
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Single query handler")
object SingleQueryHandlerTest : FrameworkTest() {
    @Test
    fun returnsTypedResult() {
        assertDoesNotThrow { MauConFramework.start(SingleQueryHandlerTest::class.java) }

        val query = GreetingQuery("World")
        assertEquals("Hello, World", QueryGateway.query(query))
        assertEquals(listOf("Hello, World"), QueryGateway.all(query))
        assertEquals("Hello, World", QueryGateway.firstNotNull(query))
        assertEquals("Hello, World", QueryGateway.reduce(query) { a, b -> "$a+$b" })
    }
}

@Injectable
class QueryHandlerComponent {
    @QueryHandler
    fun handle(query: GreetingQuery): String = "Hello, ${query.name}"

    @QueryHandler
    private fun hidden(query: GreetingQuery): String = "hidden"
}

data class GreetingQuery(val name: String) : Query<String>
