
package com.example.hydratrack.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.hydratrack.domain.model.WaterIntakeEntity
import com.example.hydratrack.domain.model.UserEntity
import com.example.hydratrack.domain.model.GoalEntity

@Database(
    entities = [
        WaterIntakeEntity::class,
        UserEntity::class,
        GoalEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class WaterDatabase : RoomDatabase() {

    abstract fun waterIntakeDao(): WaterIntakeDao

    abstract fun userDao(): UserDao

    abstract fun goalDao(): GoalDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE users ADD COLUMN birthDate TEXT"
                )
            }
        }
    }
}
