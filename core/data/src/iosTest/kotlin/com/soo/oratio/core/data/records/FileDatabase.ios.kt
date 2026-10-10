package com.soo.oratio.core.data.records

import androidx.room3.Room
import com.soo.oratio.core.data.buildOratioDatabase

internal actual fun fileOratioDatabase(path: String): OratioDatabase =
    Room.databaseBuilder(name = path, factory = OratioDatabaseConstructor::initialize).buildOratioDatabase()
