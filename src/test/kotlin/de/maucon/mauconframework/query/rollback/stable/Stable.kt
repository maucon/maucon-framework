package de.maucon.mauconframework.query.rollback.stable

import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.query.Query
import de.maucon.mauconframework.query.QueryHandler

@Injectable
class StableQueryHandler {
    @QueryHandler
    fun handle(query: StableQuery): String = "stable"
}

class StableQuery : Query<String>
