package com.openpal.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import com.openpal.R
import com.openpal.data.AppSettings
import com.openpal.data.PlatformTotals
import com.openpal.model.BrainMood
import com.openpal.model.Platform
import com.openpal.state.LiveRuntimeState
import kotlin.math.abs

/**
 * Draggable floating pill overlay shown whenever Instagram or YouTube is in the foreground.
 * Collapsed state renders only the Brain Pal mood emoji and watched total to eliminate size jumps
 * and layout glitches during silent background counting. Tapping opens quick controls.
 */
@SuppressLint("UseSwitchCompatOrMaterialCode")
class FloatingWidgetView(
  private val context: Context,
  private val windowManager: WindowManager,
  initialX: Int,
  initialY: Int,
  private val onToggleBlock: (Platform, Boolean) -> Unit,
  private val onOpenDashboard: () -> Unit,
  private val onDismissForSession: () -> Unit,
  private val onPositionCommitted: (Int, Int) -> Unit,
) {
  private val rootView: View =
    LayoutInflater.from(context).inflate(R.layout.widget_floating, null, false)

  private val collapsedContainer: LinearLayout = rootView.findViewById(R.id.collapsed_container)
  private val expandedContainer: LinearLayout = rootView.findViewById(R.id.expanded_container)
  private val moodEmojiView: TextView = rootView.findViewById(R.id.tv_mood_emoji)
  private val totalCountView: TextView = rootView.findViewById(R.id.tv_total_count)

  private val liveStatusView: TextView = rootView.findViewById(R.id.tv_live_status)
  private val igCountView: TextView = rootView.findViewById(R.id.tv_ig_count)
  private val ytCountView: TextView = rootView.findViewById(R.id.tv_yt_count)
  private val timeSpentView: TextView = rootView.findViewById(R.id.tv_time_spent)
  private val blockIgSwitch: Switch = rootView.findViewById(R.id.switch_block_ig)
  private val blockYtSwitch: Switch = rootView.findViewById(R.id.switch_block_yt)
  private val collapseButton: TextView = rootView.findViewById(R.id.btn_collapse)
  private val dismissButton: TextView = rootView.findViewById(R.id.btn_dismiss_widget)
  private val openDashboardButton: TextView = rootView.findViewById(R.id.btn_open_dashboard)

  private val layoutParams =
    WindowManager.LayoutParams(
      WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
      PixelFormat.TRANSLUCENT,
    ).apply {
      gravity = Gravity.TOP or Gravity.START
      x = initialX
      y = initialY
    }

  private var isAttached = false
  private var isExpanded = false
  private var suppressSwitchCallbacks = false

  private var renderedCollapsedKey: CollapsedKey? = null
  private var renderedExpandedKey: ExpandedKey? = null
  private var latestInputs: RenderInputs? = null

  private data class CollapsedKey(
    val totalCount: Int,
    val mood: BrainMood,
  )

  private data class ExpandedKey(
    val igCount: Int,
    val ytCount: Int,
    val totalCount: Int,
    val totalDurationMs: Long,
    val thresholdSeconds: Int,
    val igBlocked: Boolean,
    val ytBlocked: Boolean,
    val hardLocked: Boolean,
    val accessibilityConnected: Boolean,
    val activePlatform: Platform?,
  )

  private data class RenderInputs(
    val runtime: LiveRuntimeState,
    val totals: PlatformTotals,
    val settings: AppSettings,
    val todayDateKey: String,
  )

  init {
    setupTouchDragAndTap()
    collapseButton.setOnClickListener { setExpanded(false) }
    dismissButton.setOnClickListener { onDismissForSession() }
    openDashboardButton.setOnClickListener {
      setExpanded(false)
      onOpenDashboard()
    }
    blockIgSwitch.setOnCheckedChangeListener { _, isChecked ->
      if (!suppressSwitchCallbacks) onToggleBlock(Platform.INSTAGRAM, isChecked)
    }
    blockYtSwitch.setOnCheckedChangeListener { _, isChecked ->
      if (!suppressSwitchCallbacks) onToggleBlock(Platform.YOUTUBE, isChecked)
    }
  }

  fun attach() {
    if (isAttached) return
    runCatching {
      windowManager.addView(rootView, layoutParams)
      isAttached = true
    }
  }

  fun detach() {
    if (!isAttached) return
    runCatching { windowManager.removeViewImmediate(rootView) }
    isAttached = false
    isExpanded = false
    collapsedContainer.visibility = View.VISIBLE
    expandedContainer.visibility = View.GONE
    renderedCollapsedKey = null
    renderedExpandedKey = null
  }

  fun render(
    runtime: LiveRuntimeState,
    totals: PlatformTotals,
    settings: AppSettings,
    todayDateKey: String = AppSettings.currentLocalDateKey(),
  ) {
    val inputs = RenderInputs(runtime, totals, settings, todayDateKey)
    latestInputs = inputs

    val mood = BrainMood.fromCount(totals.totalCount)
    val collapsedKey = CollapsedKey(totalCount = totals.totalCount, mood = mood)
    if (renderedCollapsedKey != collapsedKey) {
      renderedCollapsedKey = collapsedKey
      moodEmojiView.text =
        when (mood) {
          BrainMood.HAPPY -> "😄"
          BrainMood.TIRED -> "😓"
          BrainMood.EXHAUSTED -> "😵"
        }
      totalCountView.text = totals.totalCount.toString()
    }

    if (isExpanded) {
      renderExpandedPanel(inputs)
    }
  }

  private fun renderExpandedPanel(inputs: RenderInputs) {
    val (runtime, totals, settings, todayDateKey) = inputs
    val active = runtime.activePlatform
    val hardLocked =
      totals.totalCount >= AppSettings.HARD_LOCK_THRESHOLD || settings.isHardLockedOn(todayDateKey)

    val key =
      ExpandedKey(
        igCount = totals.instagramCount,
        ytCount = totals.youtubeCount,
        totalCount = totals.totalCount,
        totalDurationMs = totals.totalDurationMs,
        thresholdSeconds = settings.viewThresholdSeconds,
        igBlocked = if (hardLocked) true else settings.blockInstagramReels,
        ytBlocked = if (hardLocked) true else settings.blockYouTubeShorts,
        hardLocked = hardLocked,
        accessibilityConnected = runtime.isAccessibilityConnected,
        activePlatform = active,
      )
    if (renderedExpandedKey == key) return
    renderedExpandedKey = key

    liveStatusView.text =
      when {
        hardLocked ->
          "🔒 Hard Locked until midnight (${totals.totalCount}/${AppSettings.HARD_LOCK_THRESHOLD})"
        !runtime.isAccessibilityConnected -> "Enable Accessibility Service to count"
        active != null ->
          "Watching ${active.displayName} • Silent ${settings.viewThresholdSeconds}s rule"
        else -> "Today's watched count"
      }

    igCountView.text = "${totals.instagramCount} seen today"
    ytCountView.text = "${totals.youtubeCount} seen today"

    val approxMinutes =
      ((totals.totalDurationMs / 1000L).coerceAtLeast(totals.totalCount * 15L)) / 60L
    timeSpentView.text =
      if (approxMinutes <= 0) "~${totals.totalCount * 15}s watched"
      else "~${approxMinutes}m watched today"

    suppressSwitchCallbacks = true
    blockIgSwitch.isChecked = key.igBlocked
    blockYtSwitch.isChecked = key.ytBlocked
    blockIgSwitch.isEnabled = !hardLocked
    blockYtSwitch.isEnabled = !hardLocked
    blockIgSwitch.text = if (hardLocked) "Locked" else "Block"
    blockYtSwitch.text = if (hardLocked) "Locked" else "Block"
    suppressSwitchCallbacks = false
  }

  private fun setExpanded(expanded: Boolean) {
    if (isExpanded == expanded) return
    isExpanded = expanded
    if (expanded) {
      renderedExpandedKey = null
      latestInputs?.let { renderExpandedPanel(it) }
    }
    collapsedContainer.visibility = if (expanded) View.GONE else View.VISIBLE
    expandedContainer.visibility = if (expanded) View.VISIBLE else View.GONE
    if (isAttached) {
      runCatching { windowManager.updateViewLayout(rootView, layoutParams) }
    }
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun setupTouchDragAndTap() {
    val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    var startRawX = 0f
    var startRawY = 0f
    var initialParamX = 0
    var initialParamY = 0
    var moved = false

    collapsedContainer.setOnTouchListener { _, event ->
      when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
          startRawX = event.rawX
          startRawY = event.rawY
          initialParamX = layoutParams.x
          initialParamY = layoutParams.y
          moved = false
          true
        }
        MotionEvent.ACTION_MOVE -> {
          val dx = (event.rawX - startRawX).toInt()
          val dy = (event.rawY - startRawY).toInt()
          if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
            moved = true
          }
          if (moved && isAttached) {
            val metrics = context.resources.displayMetrics
            val pillWidth = rootView.width.takeIf { it > 0 } ?: 140
            val pillHeight = rootView.height.takeIf { it > 0 } ?: 110
            layoutParams.x = (initialParamX + dx).coerceIn(0, (metrics.widthPixels - pillWidth).coerceAtLeast(0))
            layoutParams.y = (initialParamY + dy).coerceIn(48, (metrics.heightPixels - pillHeight).coerceAtLeast(48))
            runCatching { windowManager.updateViewLayout(rootView, layoutParams) }
          }
          true
        }
        MotionEvent.ACTION_UP,
        MotionEvent.ACTION_CANCEL -> {
          if (event.actionMasked == MotionEvent.ACTION_UP && !moved) {
            setExpanded(true)
          } else if (moved) {
            onPositionCommitted(layoutParams.x, layoutParams.y)
          }
          moved = false
          true
        }
        else -> false
      }
    }
  }
}
