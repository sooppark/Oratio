package com.soo.oratio.core.data.records

import androidx.room3.Room
import com.soo.oratio.core.data.buildOratioDatabase

internal actual fun inMemoryOratioDatabase(): OratioDatabase =
    Room.inMemoryDatabaseBuilder(factory = OratioDatabaseConstructor::initialize).buildOratioDatabase()
