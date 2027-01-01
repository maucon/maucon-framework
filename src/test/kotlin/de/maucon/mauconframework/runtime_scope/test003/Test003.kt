package de.maucon.mauconframework.runtime_scope.test003

import de.maucon.mauconframework.di.Provider
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.di.annotation.Qualifier

class Test003

class Resource(val name: String)

@Injectable
class ResourceConsumer(
    val unqualified: Provider<Resource>,
    @Qualifier("primary") val primary: Provider<Resource>,
    @Qualifier("secondary") val secondary: Provider<Resource>
)
