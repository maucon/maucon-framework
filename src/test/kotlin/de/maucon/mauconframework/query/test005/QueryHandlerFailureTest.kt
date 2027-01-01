package de.maucon.mauconframework.query.test005

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.query.Query
import de.maucon.mauconframework.query.QueryGateway
import de.maucon.mauconframework.query.QueryHandler
import de.maucon.mauconframework.query.exception.QueryExecutionException
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows

@DisplayName("Query handler failure")
object QueryHandlerFailureTest : FrameworkTest() {
    @Test
    fun wrapsHandlerFailureWithOriginalCauseAndStopsRemainingHandlers() {
        assertDoesNotThrow { MauConFramework.start(QueryHandlerFailureTest::class.java) }

        val exception = assertThrows<QueryExecutionException> { QueryGateway.all(FailureQuery()) }
        assertEquals(IllegalStateException::class, exception.cause!!::class)
        assertFalse(FailureState.followingInvoked)

        val singleException = assertThrows<QueryExecutionException> { QueryGateway.query(SingleFailureQuery()) }
        assertEquals(IllegalStateException::class, singleException.cause!!::class)
    }
}

object FailureState {
    var followingInvoked = false
}

@Injectable
class FailingHandler1 {
    @QueryHandler(priority = 1)
    fun handle(query: FailureQuery): String = throw IllegalStateException("query failure")
}

@Injectable
class FailingHandler2 {
    @QueryHandler(priority = 2)
    fun handle(query: FailureQuery): String {
        FailureState.followingInvoked = true
        return "unreachable"
    }
}

@Injectable
class SingleFailingHandler {
    @QueryHandler
    fun handle(query: SingleFailureQuery): String = throw IllegalStateException("single failure")
}

class FailureQuery : Query<String>

class SingleFailureQuery : Query<String>
