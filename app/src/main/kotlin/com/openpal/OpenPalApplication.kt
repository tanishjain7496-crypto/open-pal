package com.openpal

import android.app.Application
import android.content.Context
import com.openpal.blocking.BlockingCoordinator
import com.openpal.data.AppSettings
import com.openpal.data.DefaultViewRepository
import com.openpal.data.PrefsManager
import com.openpal.data.ViewDatabase
import com.openpal.data.ViewRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class OpenPalApplication : Application() {
  lateinit var database: ViewDatabase
    private set

  lateinit var prefsManager: PrefsManager
    private set

  lateinit var viewRepository: ViewRepository
    private set

  lateinit var blockingCoordinator: BlockingCoordinator
    private set

  private val _currentDateKey = MutableStateFlow(AppSettings.currentLocalDateKey())
  val currentDateKey: StateFlow<String> = _currentDateKey.asStateFlow()

  override fun onCreate() {
    super.onCreate()
    database = ViewDatabase.getInstance(this)
    prefsManager = PrefsManager(this, dateKeyProvider = { refreshCurrentDateKey() })
    viewRepository =
      DefaultViewRepository(
        dao = database.viewDao(),
        dateKeyFlow = currentDateKey,
      )
    blockingCoordinator = BlockingCoordinator()
  }

  /** Refreshes [currentDateKey] so midnight rollovers unlock and reset today's stats promptly. */
  fun refreshCurrentDateKey(): String {
    val latest = AppSettings.currentLocalDateKey()
    if (_currentDateKey.value != latest) {
      _currentDateKey.value = latest
    }
    return latest
  }

  companion object {
    fun from(context: Context): OpenPalApplication =
      context.applicationContext as OpenPalApplication
  }
}
