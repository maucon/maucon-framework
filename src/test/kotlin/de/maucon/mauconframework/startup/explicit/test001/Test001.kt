package de.maucon.mauconframework.startup.explicit.test001

import de.maucon.mauconframework.di.annotation.Configuration
import de.maucon.mauconframework.di.annotation.Injectable

class Test001

@Injectable
class Included

@Injectable
class Excluded

@Configuration
class ConfigurationA {
    @Injectable
    fun product(): Product = Product()
}

class Product
