package com.example

import com.example.effects.DoomLightningGenerator
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DoomLightningGeneratorTest {

  @Test
  fun `generates midpoint displacement trunk with exact endpoints and branches`() {
    val segments =
      DoomLightningGenerator.generateBolt(
        startX = 120f,
        startY = 0f,
        endX = 160f,
        endY = 200f,
        displacement = 36f,
        generations = 4,
        branchChance = 0.65f,
        maxBranchDepth = 2,
        random = Random(42L),
      )

    val trunk = segments.filter { it.depth == 0 }
    val branches = segments.filter { it.depth > 0 }

    // 2^4 == 16 primary trunk segments
    assertEquals(16, trunk.size)
    assertEquals(120f, trunk.first().x1, 0.01f)
    assertEquals(0f, trunk.first().y1, 0.01f)
    assertEquals(160f, trunk.last().x2, 0.01f)
    assertEquals(200f, trunk.last().y2, 0.01f)
    assertTrue("Expected at least one procedural branch", branches.isNotEmpty())
  }

  @Test
  fun `same seed produces deterministic lightning geometry`() {
    val boltA =
      DoomLightningGenerator.generateBolt(
        startX = 0f,
        startY = 0f,
        endX = 100f,
        endY = 100f,
        random = Random(17122026L),
      )
    val boltB =
      DoomLightningGenerator.generateBolt(
        startX = 0f,
        startY = 0f,
        endX = 100f,
        endY = 100f,
        random = Random(17122026L),
      )
    assertEquals(boltA, boltB)
  }
}
