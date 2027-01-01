package de.maucon.mauconframework.query.validation

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.query.Query
import de.maucon.mauconframework.query.QueryHandler
import de.maucon.mauconframework.query.exception.InvalidQueryHandlerParameterSizeException
import de.maucon.mauconframework.query.exception.InvalidQueryHandlerParameterTypeException
import de.maucon.mauconframework.query.exception.InvalidQueryHandlerReturnTypeException
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertContains
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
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

data class TextQuery(val text: String) : Query<String>
