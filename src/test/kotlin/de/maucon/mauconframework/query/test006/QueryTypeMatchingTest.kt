package de.maucon.mauconframework.query.test006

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

@DisplayName("Query type matching")
object QueryTypeMatchingTest : FrameworkTest() {
    @Test
    fun dispatchesBasedOnQueryAssignability() {
        assertDoesNotThrow { MauConFramework.start(QueryTypeMatchingTest::class.java) }

        assertEquals("base", QueryGateway.query(BaseQuery()))
        assertEquals(listOf("base"), QueryGateway.all(BaseQuery()))
        assertEquals(listOf("base", "specific"), QueryGateway.all(SpecificQuery()))
        assertThrows<AmbiguousQueryHandlerException> { QueryGateway.query(SpecificQuery()) }
    }
}

@Injectable
class BaseHandler {
    @QueryHandler
    fun handle(query: BaseQuery): String = "base"
}

@Injectable
class SpecificHandler {
    @QueryHandler
    fun handle(query: SpecificQuery): String = "specific"
}

open class BaseQuery : Query<String>

class SpecificQuery : BaseQuery()
