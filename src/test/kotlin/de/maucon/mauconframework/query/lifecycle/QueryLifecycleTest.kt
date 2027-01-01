package de.maucon.mauconframework.query.lifecycle

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.query.Query
import de.maucon.mauconframework.query.QueryGateway
import de.maucon.mauconframework.query.QueryHandler
import de.maucon.mauconframework.query.exception.AmbiguousQueryHandlerException
import de.maucon.mauconframework.query.exception.QueryHandlerNotFoundException
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows

@DisplayName("Query lifecycle and diagnostics")
class QueryLifecycleTest : FrameworkTest() {
    @Test
    fun stopClearsQueryHandlersAndAllowsRestart() {
        assertDoesNotThrow { MauConFramework.start(QueryLifecycleHandler::class.java) }
        assertEquals("lifecycle", QueryGateway.query(LifecycleQuery()))

        val descriptor = MauConFramework.diagnostics().queryHandlers.single {
            it.queryType == LifecycleQuery::class.java
        }
        assertEquals(QueryLifecycleHandler::class.java, descriptor.handlerClassType)
        assertEquals("handle", descriptor.handlerMethodName)
        assertEquals(String::class.java, descriptor.resultType)
        assertEquals(5, descriptor.priority)

        MauConFramework.stop()
        assertTrue(MauConFramework.diagnostics().queryHandlers.isEmpty())
        assertThrows<QueryHandlerNotFoundException> { QueryGateway.query(LifecycleQuery()) }

        MauConFramework.clearCache()
        assertDoesNotThrow { MauConFramework.start(QueryLifecycleHandler::class.java) }
        assertEquals("lifecycle", QueryGateway.query(LifecycleQuery()))
    }

    @Test
    fun duplicateStartsAccumulateQueryHandlers() {
        assertDoesNotThrow { MauConFramework.start(QueryLifecycleHandler::class.java) }
        assertDoesNotThrow { MauConFramework.start(QueryLifecycleHandler::class.java) }

        val diagnostics = MauConFramework.diagnostics()
        assertEquals(2, diagnostics.queryHandlers.count { it.queryType == LifecycleQuery::class.java })
        assertEquals(listOf("lifecycle", "lifecycle"), QueryGateway.all(LifecycleQuery()))
        assertThrows<AmbiguousQueryHandlerException> { QueryGateway.query(LifecycleQuery()) }
    }
}

@Injectable
class QueryLifecycleHandler {
    @QueryHandler(priority = 5)
    fun handle(query: LifecycleQuery): String = "lifecycle"
}

class LifecycleQuery : Query<String>
