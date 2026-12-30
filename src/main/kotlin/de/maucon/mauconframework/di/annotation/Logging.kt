package de.maucon.mauconframework.di.annotation

import de.maucon.mauconframework.di.exception.InvalidLoggerException

/**
 * Injects an SLF4J logger for the owning class.
 *
 * The parameter must be of type [org.slf4j.Logger]; otherwise an
 * [InvalidLoggerException] is thrown.
 */
@Target(AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
annotation class Logging