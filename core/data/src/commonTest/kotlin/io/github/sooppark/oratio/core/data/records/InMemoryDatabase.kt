package io.github.sooppark.oratio.core.data.records

/** A fresh in-memory database with the production driver and settings (jvmTest / iosTest actuals). */
internal expect fun inMemoryOratioDatabase(): OratioDatabase
