package de.maucon.mauconframework.lifecycle.failed_constructor_scope.test001

import de.maucon.mauconframework.di.RuntimeScope
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.runtime_scope.test001.Server

class Test001

@Injectable
class FailingConstructor {
    init {
        val scope = RuntimeScope.open("constructor-failure")
        scope.bind(Server::class, Server("leaked-constructor-failure"))
        throw IllegalStateException("constructor failed")
    }
}
