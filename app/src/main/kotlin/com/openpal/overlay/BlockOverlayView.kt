package com.openpal.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import com.openpal.R
import com.openpal.model.Platform

/**
 * Full-screen calm shield overlay displayed over Instagram Reels or YouTube Shorts when
 * Overlay Shield blocking mode is active.
 */
class BlockOverlayView(
  context: Context,
  private val windowManager: WindowManager,
  private val onLeaveRequested: (Platform) -> Unit,
  private val onSnoozeRequested: (Platform) -> Unit,
  private val onOpenAppRequested: () -> Unit,
) {
  private val rootView: View =
    LayoutInflater.from(context).inflate(R.layout.overlay_blocked, null, false)

  private val titleView: TextView = rootView.findViewById(R.id.tv_block_title)
  private val subtitleView: TextView = rootView.findViewById(R.id.tv_block_subtitle)
  private val statsView: TextView = rootView.findViewById(R.id.tv_blocked_stats)
  private val leaveButton: TextView = rootView.findViewById(R.id.btn_leave_shorts)
  private val snoozeButton: TextView = rootView.findViewById(R.id.btn_snooze_block)
  private val openSettingsButton: TextView = rootView.findViewById(R.id.btn_open_settings)

  private val layoutParams =
    WindowManager.LayoutParams(
      WindowManager.LayoutParams.MATCH_PARENT,
      WindowManager.LayoutParams.MATCH_PARENT,
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
      WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
      PixelFormat.TRANSLUCENT,
    ).apply {
      gravity = Gravity.CENTER
    }

  private var isAttached = false
  private var currentPlatform: Platform = Platform.INSTAGRAM

  init {
    leaveButton.setOnClickListener { onLeaveRequested(currentPlatform) }
    snoozeButton.setOnClickListener { onSnoozeRequested(currentPlatform) }
    openSettingsButton.setOnClickListener { onOpenAppRequested() }
  }

  fun show(platform: Platform, totalBlockedCount: Int, isHardLocked: Boolean = false) {
    currentPlatform = platform
    if (isHardLocked) {
      titleView.text = "${platform.displayName} ${platform.contentNounPlural} Hard-Locked"
      subtitleView.text =
        "Daily 300-reel limit reached. Unblocking Instagram & YouTube short-form video is disabled until midnight."
      statsView.text =
        "🔒 Hard Lock Active • Protected you $totalBlockedCount ${if (totalBlockedCount == 1) "time" else "times"}"
      snoozeButton.visibility = View.GONE
    } else {
      titleView.text = "${platform.displayName} ${platform.contentNounPlural} Blocked"
      subtitleView.text =
        "OPEN PAL blocked ${platform.contentNounPlural} to keep your focus protected. Tap below to head back."
      statsView.text =
        "Protected you $totalBlockedCount ${if (totalBlockedCount == 1) "time" else "times"}"
      snoozeButton.visibility = View.VISIBLE
    }
    leaveButton.text = "Leave ${platform.contentNounPlural}"

    if (!isAttached) {
      runCatching {
        windowManager.addView(rootView, layoutParams)
        isAttached = true
      }
    }
  }

  fun hide() {
    if (!isAttached) return
    runCatching { windowManager.removeViewImmediate(rootView) }
    isAttached = false
  }
}
