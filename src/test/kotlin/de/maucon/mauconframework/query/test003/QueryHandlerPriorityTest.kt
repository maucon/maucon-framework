package de.maucon.mauconframework.query.test003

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

@DisplayName("Query handler ordering")
object QueryHandlerPriorityTest : FrameworkTest() {
    @Test
    fun ordersByPriorityThenClassAndMethodName() {
        assertDoesNotThrow { MauConFramework.start(QueryHandlerPriorityTest::class.java) }

        assertEquals(
            listOf("early", "alpha", "zeta", "multiAlpha", "multiZeta"),
            QueryGateway.all(OrderQuery())
        )
    }
}

@Injectable
class EarlyHandler {
    @QueryHandler(priority = 0)
    fun handle(query: OrderQuery): String = "early"
}

@Injectable
class AlphaHandler {
    @QueryHandler(priority = 1)
    fun handle(query: OrderQuery): String = "alpha"
}

@Injectable
class ZetaHandler {
    @QueryHandler(priority = 1)
    fun handle(query: OrderQuery): String = "zeta"
}

@Injectable
class MultiHandler {
    @QueryHandler(priority = 2)
    fun zeta(query: OrderQuery): String = "multiZeta"

    @QueryHandler(priority = 2)
    fun alpha(query: OrderQuery): String = "multiAlpha"
}

class OrderQuery : Query<String>
