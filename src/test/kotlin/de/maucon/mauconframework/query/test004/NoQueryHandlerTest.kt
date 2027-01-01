package de.maucon.mauconframework.query.test004

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.query.Query
import de.maucon.mauconframework.query.QueryGateway
import de.maucon.mauconframework.query.exception.QueryHandlerNotFoundException
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows

@DisplayName("Missing query handler")
object NoQueryHandlerTest : FrameworkTest() {
    @Test
    fun reportsMissingHandlerForSingleAndReducedQueries() {
        assertDoesNotThrow { MauConFramework.start(NoQueryHandlerTest::class.java) }

        val query = UnhandledQuery()
        val exception = assertThrows<QueryHandlerNotFoundException> { QueryGateway.query(query) }
        assertContains(exception.message!!, "UnhandledQuery")
        assertEquals(emptyList(), QueryGateway.all(query))
        assertNull(QueryGateway.firstNotNull(query))
        assertThrows<QueryHandlerNotFoundException> { QueryGateway.reduce(query) { a, b -> a + b } }
    }
}

class UnhandledQuery : Query<String>
