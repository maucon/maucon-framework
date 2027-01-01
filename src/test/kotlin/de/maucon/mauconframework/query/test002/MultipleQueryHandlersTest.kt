package de.maucon.mauconframework.query.test002

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.query.Query
import de.maucon.mauconframework.query.QueryGateway
import de.maucon.mauconframework.query.QueryHandler
import de.maucon.mauconframework.query.exception.AmbiguousQueryHandlerException
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows

@DisplayName("Multiple query handlers")
object MultipleQueryHandlersTest : FrameworkTest() {
    @Test
    fun aggregatesResultsInPriorityOrder() {
        assertDoesNotThrow { MauConFramework.start(MultipleQueryHandlersTest::class.java) }

        val score = ScoreQuery(10)
        assertEquals(listOf(11, 12), QueryGateway.all(score))
        assertEquals(23, QueryGateway.reduce(score) { a, b -> a + b })
        assertEquals(11, QueryGateway.firstNotNull(score))
        assertThrows<AmbiguousQueryHandlerException> { QueryGateway.query(score) }

        val nullable = NullableQuery()
        assertEquals(listOf(null, 42), QueryGateway.all(nullable))
        assertEquals(42, QueryGateway.firstNotNull(nullable))
    }
}

@Injectable
class ScoreHandler1 {
    @QueryHandler(priority = 2)
    fun handle(query: ScoreQuery): Int = query.base + 2
}

@Injectable
class ScoreHandler2 {
    @QueryHandler(priority = 1)
    fun handle(query: ScoreQuery): Int = query.base + 1
}

@Injectable
class NullableHandler1 {
    @QueryHandler(priority = 1)
    fun handle(query: NullableQuery): Int? = null
}

@Injectable
class NullableHandler2 {
    @QueryHandler(priority = 2)
    fun handle(query: NullableQuery): Int? = 42
}

data class ScoreQuery(val base: Int) : Query<Int>

class NullableQuery : Query<Int?>
