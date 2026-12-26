package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [ConversionRecord::class],
  version = 1,
  exportSchema = false,
)
abstract class ExtractDatabase : RoomDatabase() {
  abstract fun conversionDao(): ConversionDao

  companion object {
    @Volatile
    private var instance: ExtractDatabase? = null

    fun getInstance(context: Context): ExtractDatabase {
      return instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          ExtractDatabase::class.java,
          "extract_history.db",
        ).build().also { instance = it }
      }
    }
  }
}
