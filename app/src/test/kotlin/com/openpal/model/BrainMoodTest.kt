package com.openpal.model

import org.junit.Assert.assertEquals
import org.junit.Test

class BrainMoodTest {
  @Test
  fun thresholds_mapToHappyTiredExhausted() {
    assertEquals(BrainMood.HAPPY, BrainMood.fromCount(0))
    assertEquals(BrainMood.HAPPY, BrainMood.fromCount(99))
    assertEquals(BrainMood.TIRED, BrainMood.fromCount(100))
    assertEquals(BrainMood.TIRED, BrainMood.fromCount(200))
    assertEquals(BrainMood.EXHAUSTED, BrainMood.fromCount(201))
  }
}
