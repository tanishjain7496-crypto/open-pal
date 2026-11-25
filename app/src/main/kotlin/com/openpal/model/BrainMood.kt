package com.openpal.model

/** Expressive Brain Pal mood state based on total Reels & Shorts watched. */
enum class BrainMood(val label: String, val subtitle: String) {
  HAPPY(
    label = "Happy",
    subtitle = "Brain is fresh & focused",
  ),
  TIRED(
    label = "A Bit Tired",
    subtitle = "100–200 clips watched — take a breather",
  ),
  EXHAUSTED(
    label = "Exhausted",
    subtitle = "Over 200 clips! Time to block & rest",
  );

  companion object {
    fun fromCount(count: Int): BrainMood =
      when {
        count < 100 -> HAPPY
        count <= 200 -> TIRED
        else -> EXHAUSTED
      }
  }
}
