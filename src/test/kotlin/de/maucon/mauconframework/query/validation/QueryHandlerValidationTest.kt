package de.maucon.mauconframework.query.validation

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.query.Query
import de.maucon.mauconframework.query.QueryGateway
import de.maucon.mauconframework.query.QueryHandler
import de.maucon.mauconframework.query.exception.InvalidQueryHandlerParameterSizeException
import de.maucon.mauconframework.query.exception.InvalidQueryHandlerParameterTypeException
import de.maucon.mauconframework.query.exception.InvalidQueryHandlerReturnTypeException
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertContains
import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows

@DisplayName("Query handler validation")
class QueryHandlerValidationTest : FrameworkTest() {
    @Test
    fun rejectsUnitReturningHandler() {
        val exception = assertThrows<InvalidQueryHandlerReturnTypeException> { start(UnitHandler::class.java) }
        assertContains(exception.message!!, "must return a value")
    }

    @Test
    fun rejectsMissingParameter() {
        val exception = assertThrows<InvalidQueryHandlerParameterSizeException> {
            start(MissingParameterHandler::class.java)
        }
        assertContains(exception.message!!, "exactly one parameter")
    }

    @Test
    fun rejectsTooManyParameters() {
        val exception = assertThrows<InvalidQueryHandlerParameterSizeException> {
            start(TooManyParametersHandler::class.java)
        }
        assertContains(exception.message!!, "exactly one parameter")
    }

    @Test
    fun rejectsNonQueryParameter() {
        val exception = assertThrows<InvalidQueryHandlerParameterTypeException> {
            start(NonQueryParameterHandler::class.java)
        }
        assertContains(exception.message!!, "implementing")
    }

    @Test
    fun rejectsMismatchedResultType() {
        val exception = assertThrows<InvalidQueryHandlerReturnTypeException> { start(WrongResultHandler::class.java) }
        assertContains(exception.message!!, "must return java.lang.String")
    }

    @Test
    fun rejectsGenericQueryParameter() {
        val exception = assertThrows<InvalidQueryHandlerParameterTypeException> {
            start(GenericQueryParameterHandler::class.java)
        }
        assertContains(exception.message!!, "without generic parameters")
    }

    @Test
    fun rejectsMismatchedGenericResultType() {
        val exception = assertThrows<InvalidQueryHandlerReturnTypeException> {
            start(WrongGenericResultHandler::class.java)
        }
        assertContains(exception.message!!, "must return")
    }

    @Test
    fun rejectsNullableReturnForNonNullQuery() {
        val exception = assertThrows<InvalidQueryHandlerReturnTypeException> {
            start(NullableReturnHandler::class.java)
        }
        assertContains(exception.message!!, "must return")
    }

    @Test
    fun rejectsNullableNestedReturnForNonNullQuery() {
        val exception = assertThrows<InvalidQueryHandlerReturnTypeException> {
            start(NullableItemListReturnHandler::class.java)
        }
        assertContains(exception.message!!, "must return")
    }

    @Test
    fun acceptsNullableReturnForNullableQuery() {
        assertDoesNotThrow { start(NullableQueryHandler::class.java) }
        assertEquals("ok", QueryGateway.query(NullableTextQuery()))
    }

    @Test
    fun acceptsNonNullReturnForNullableQuery() {
        assertDoesNotThrow { start(NonNullNullableQueryHandler::class.java) }
        assertEquals("ok", QueryGateway.query(NullableTextQuery()))
    }

    @Test
    fun acceptsCompatibleGenericResultType() {
        assertDoesNotThrow { start(CorrectGenericResultHandler::class.java) }
        assertEquals(listOf("ok"), QueryGateway.query(StringListQuery()))
    }

    @Test
    fun acceptsCovariantGenericResultType() {
        assertDoesNotThrow { start(CovariantGenericResultHandler::class.java) }
        assertEquals(1, QueryGateway.query(NumberListQuery()).single())
    }

    @Test
    fun rejectsUnresolvableGenericReturnTypes() {
        listOf(
            GenericReturnHandler::class.java,
            GenericListReturnHandler::class.java,
            GenericArrayReturnHandler::class.java
        ).forEach { handler ->
            val exception = assertThrows<InvalidQueryHandlerReturnTypeException> { start(handler) }
            assertContains(exception.message!!, "must return")
        }
    }

    @Test
    fun acceptsArrayResultType() {
        assertDoesNotThrow { start(StringArrayHandler::class.java) }
        assertEquals(listOf("ok"), QueryGateway.query(StringArrayQuery()).toList())
    }

    @Test
    fun rejectsMismatchedArrayResultType() {
        val exception = assertThrows<InvalidQueryHandlerReturnTypeException> {
            start(WrongArrayResultHandler::class.java)
        }
        assertContains(exception.message!!, "must return")
    }

    @Test
    fun acceptsNestedGenericArrayResultType() {
        assertDoesNotThrow { start(NestedGenericArrayHandler::class.java) }
        assertEquals(listOf(listOf("ok")), QueryGateway.query(NestedGenericArrayQuery()).toList())
    }

    @Test
    fun rejectsMismatchedNestedGenericArrayResultType() {
        val exception = assertThrows<InvalidQueryHandlerReturnTypeException> {
            start(WrongNestedGenericArrayHandler::class.java)
        }
        assertContains(exception.message!!, "must return")
    }

    private fun start(vararg handlers: Class<*>) {
        MauConFramework.start(handlers.toList())
    }
}

@Injectable
class UnitHandler {
    @QueryHandler
    fun handle(query: TextQuery) {
    }
}

@Injectable
class MissingParameterHandler {
    @QueryHandler
    fun handle(): String = "missing"
}

@Injectable
class TooManyParametersHandler {
    @QueryHandler
    fun handle(query: TextQuery, extra: Int): String = "$query$extra"
}

@Injectable
class NonQueryParameterHandler {
    @QueryHandler
    fun handle(value: String): String = value
}

@Injectable
class WrongResultHandler {
    @QueryHandler
    fun handle(query: TextQuery): Int = 1
}

@Injectable
class NullableReturnHandler {
    @QueryHandler
    fun handle(query: TextQuery): String? = null
}

@Injectable
class NullableItemListReturnHandler {
    @QueryHandler
    fun handle(query: StringListQuery): List<String?> = listOf(null)
}

@Injectable
class NullableQueryHandler {
    @QueryHandler
    fun handle(query: NullableTextQuery): String? = "ok"
}

@Injectable
class NonNullNullableQueryHandler {
    @QueryHandler
    fun handle(query: NullableTextQuery): String = "ok"
}

@Injectable
class GenericQueryParameterHandler {
    @QueryHandler
    fun handle(query: Query<String>): String = "generic"
}

@Injectable
class WrongGenericResultHandler {
    @QueryHandler
    fun handle(query: StringListQuery): List<Int> = listOf(1)
}

@Injectable
class CorrectGenericResultHandler {
    @QueryHandler
    fun handle(query: StringListQuery): List<String> = listOf("ok")
}

@Injectable
class CovariantGenericResultHandler {
    @QueryHandler
    fun handle(query: NumberListQuery): List<Int> = listOf(1)
}

@Injectable
class GenericReturnHandler {
    @QueryHandler
    fun <T> handle(query: TextQuery): T = throw IllegalStateException()
}

@Injectable
class GenericListReturnHandler {
    @QueryHandler
    fun <T> handle(query: TextQuery): List<T> = throw IllegalStateException()
}

@Injectable
class GenericArrayReturnHandler {
    @QueryHandler
    fun <T> handle(query: TextQuery): Array<T> = throw IllegalStateException()
}

@Injectable
class StringArrayHandler {
    @QueryHandler
    fun handle(query: StringArrayQuery): Array<String> = arrayOf("ok")
}

@Injectable
class WrongArrayResultHandler {
    @QueryHandler
    fun handle(query: StringArrayQuery): Array<Int> = arrayOf(1)
}

@Injectable
class NestedGenericArrayHandler {
    @QueryHandler
    fun handle(query: NestedGenericArrayQuery): Array<List<String>> = arrayOf(listOf("ok"))
}

@Injectable
class WrongNestedGenericArrayHandler {
    @QueryHandler
    fun handle(query: NestedGenericArrayQuery): Array<List<Int>> = arrayOf(listOf(1))
}

data class TextQuery(val text: String) : Query<String>

class NullableTextQuery : Query<String?>

class StringListQuery : Query<List<String>>

class NumberListQuery : Query<List<Number>>

class StringArrayQuery : Query<Array<String>>

class NestedGenericArrayQuery : Query<Array<List<String>>>
