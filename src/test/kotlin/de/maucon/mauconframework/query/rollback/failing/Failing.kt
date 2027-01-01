package de.maucon.mauconframework.query.rollback.failing

import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.initializer.Initializer
import de.maucon.mauconframework.query.Query
import de.maucon.mauconframework.query.QueryHandler

@Injectable
class FailingQueryHandler {
    @QueryHandler
    fun handle(query: FailingQuery): String = "failing"
}

class FailingQuery : Query<String>

@Injectable
class FailingInitializer {
    @Initializer
    fun initialize() {
        throw IllegalStateException("initializer failure")
    }
}
