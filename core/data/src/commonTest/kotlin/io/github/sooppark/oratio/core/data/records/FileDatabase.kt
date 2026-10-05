package io.github.sooppark.oratio.core.data.records

/** The database in the file at [path], opened like the app opens `oratio.db` (jvmTest / iosTest actuals). */
internal expect fun fileOratioDatabase(path: String): OratioDatabase
