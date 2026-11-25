package com.openpal

import android.app.Application
import android.content.Context
import com.openpal.blocking.BlockingCoordinator
import com.openpal.data.DefaultViewRepository
import com.openpal.data.PrefsManager
import com.openpal.data.ViewDatabase
import com.openpal.data.ViewRepository

class OpenPalApplication : Application() {
  lateinit var database: ViewDatabase
    private set

  lateinit var prefsManager: PrefsManager
    private set

  lateinit var viewRepository: ViewRepository
    private set

  lateinit var blockingCoordinator: BlockingCoordinator
    private set

  override fun onCreate() {
    super.onCreate()
    database = ViewDatabase.getInstance(this)
    prefsManager = PrefsManager(this)
    viewRepository = DefaultViewRepository(database.viewDao())
    blockingCoordinator = BlockingCoordinator()
  }

  companion object {
    fun from(context: Context): OpenPalApplication =
      context.applicationContext as OpenPalApplication
  }
}
