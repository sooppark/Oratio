package io.github.sooppark.oratio.core.data.records

import androidx.room3.Room
import io.github.sooppark.oratio.core.data.buildOratioDatabase

internal actual fun fileOratioDatabase(path: String): OratioDatabase =
    Room.databaseBuilder(name = path, factory = OratioDatabaseConstructor::initialize).buildOratioDatabase()
