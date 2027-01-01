package de.maucon.mauconframework.runtime_scope.primitive.test001

import de.maucon.mauconframework.di.Provider
import de.maucon.mauconframework.di.annotation.Configuration
import de.maucon.mauconframework.di.annotation.Injectable

class Test001

@Configuration
class PrimitiveConfig {
    @Injectable
    fun answer(): Int = 42
}

@Injectable
class IntConsumer(
    val direct: Int,
    val provider: Provider<Int>
) {
    fun providerValue(): Int = provider.get()
}
