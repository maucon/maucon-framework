package de.maucon.mauconframework.lifecycle.failed_start_scope.test001

import de.maucon.mauconframework.di.RuntimeScope
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.initializer.Initializer
import de.maucon.mauconframework.runtime_scope.test001.Server

class Test001

@Injectable
class ConstructorScopeComponent {
    init {
        val scope = RuntimeScope.open("constructor-scope")
        scope.bind(Server::class, Server("leaked-constructor"))
    }
}

@Injectable
class InitializerScopeFailure {
    @Initializer
    fun initialize() {
        val scope = RuntimeScope.open("initializer-scope")
        scope.bind<Server>(Server("leaked-initializer"))
        throw IllegalStateException("initializer failed")
    }
}
