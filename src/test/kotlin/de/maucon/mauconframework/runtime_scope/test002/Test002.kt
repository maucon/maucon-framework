package de.maucon.mauconframework.runtime_scope.test002

import de.maucon.mauconframework.di.Provider
import de.maucon.mauconframework.di.annotation.Configuration
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.di.annotation.Qualifier

class Test002

class MissingType

class AmbiguousType(val name: String)

@Configuration
class AmbiguousConfig {
    @Injectable("one")
    fun one(): AmbiguousType = AmbiguousType("one")

    @Injectable("two")
    fun two(): AmbiguousType = AmbiguousType("two")
}

@Injectable
class ProviderConsumer(
    val missing: Provider<MissingType>,
    @Qualifier("absent") val absent: Provider<MissingType>,
    val ambiguous: Provider<AmbiguousType>,
    @Qualifier("one") val one: Provider<AmbiguousType>,
    @Qualifier("two") val two: Provider<AmbiguousType>
)
