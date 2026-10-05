package io.github.sooppark.oratio.core.data.records

import androidx.room3.Room
import io.github.sooppark.oratio.core.data.buildOratioDatabase

internal actual fun inMemoryOratioDatabase(): OratioDatabase =
    Room.inMemoryDatabaseBuilder(factory = OratioDatabaseConstructor::initialize).buildOratioDatabase()
