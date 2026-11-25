package com.openpal.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ViewEntry::class], version = 1, exportSchema = false)
abstract class ViewDatabase : RoomDatabase() {
  abstract fun viewDao(): ViewDao

  companion object {
    @Volatile private var instance: ViewDatabase? = null

    fun getInstance(context: Context): ViewDatabase {
      return instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                ViewDatabase::class.java,
                "open_pal_views.db",
              )
              .build()
              .also { instance = it }
        }
    }
  }
}
