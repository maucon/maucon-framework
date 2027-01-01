package de.maucon.mauconframework.runtime_scope.test004

import de.maucon.mauconframework.di.Provider
import de.maucon.mauconframework.di.annotation.Injectable

class Test004

class Token(val value: Int)

@Injectable
class TokenConsumer(val token: Provider<Token>)
