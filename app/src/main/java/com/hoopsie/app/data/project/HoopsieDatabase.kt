package com.hoopsie.app.data.project

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [ProjectEntity::class], version = 1, exportSchema = true)
abstract class HoopsieDatabase : RoomDatabase() {
    abstract fun projects(): ProjectDao
}
