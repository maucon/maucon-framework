package de.maucon.mauconframework.di.unresolved_dependency.test003

import de.maucon.mauconframework.di.annotation.Configuration
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.di.annotation.Qualifier

class Test003

@Configuration
class ConfigurationA {
    @Injectable
    fun listOne(): List<String> = listOf("1")

    @Injectable
    fun listThree(listOne: List<String>): List<Int> = listOf(3)
}

@Injectable
class ServiceA(@Qualifier("foo") val listOne: List<String>)
