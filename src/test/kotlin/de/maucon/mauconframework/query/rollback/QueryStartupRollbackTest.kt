package de.maucon.mauconframework.query.rollback

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.initializer.exception.InitializeMethodInvocationException
import de.maucon.mauconframework.query.QueryGateway
import de.maucon.mauconframework.query.exception.QueryHandlerNotFoundException
import de.maucon.mauconframework.query.rollback.failing.FailingInitializer
import de.maucon.mauconframework.query.rollback.failing.FailingQuery
import de.maucon.mauconframework.query.rollback.stable.StableQuery
import de.maucon.mauconframework.query.rollback.stable.StableQueryHandler
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows

@DisplayName("Failed query startup cleanup")
class QueryStartupRollbackTest : FrameworkTest() {
    @Test
    fun failedStartupRestoresPreviousQueryRegistrations() {
        assertDoesNotThrow { MauConFramework.start(StableQueryHandler::class.java) }
        assertEquals("stable", QueryGateway.query(StableQuery()))

        val exception = assertThrows<InitializeMethodInvocationException> {
            MauConFramework.start(FailingInitializer::class.java)
        }
        assertEquals(IllegalStateException::class, exception.cause!!::class)

        assertTrue(MauConFramework.diagnostics().queryHandlers.none { it.queryType == FailingQuery::class.java })
        assertThrows<QueryHandlerNotFoundException> { QueryGateway.query(FailingQuery()) }
        assertEquals("stable", QueryGateway.query(StableQuery()))
    }
}
