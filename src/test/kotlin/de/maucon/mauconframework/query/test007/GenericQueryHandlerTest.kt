package de.maucon.mauconframework.query.test007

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

@DisplayName("Generic query type resolution")
object GenericQueryHandlerTest : FrameworkTest() {
    @Test
    fun resolvesResultTypeThroughGenericQuerySupertype() {
        assertDoesNotThrow { MauConFramework.start(GenericQueryHandlerTest::class.java) }

        assertEquals("generic", QueryGateway.query(StringQuery()))
    }
}

@Injectable
class GenericQueryHandler {
    @QueryHandler
    fun handle(query: StringQuery): String = "generic"
}

open class GenericQuery<T> : Query<T>

class StringQuery : GenericQuery<String>()
