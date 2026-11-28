package com.example.effects

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * A single segment of a procedurally generated lightning bolt.
 * [depth] == 0 represents the primary trunk; higher depths are finer arcane branches.
 */
data class LightningSegment(
  val x1: Float,
  val y1: Float,
  val x2: Float,
  val y2: Float,
  val depth: Int = 0,
  val intensity: Float = 1f,
)

/**
 * Procedural midpoint-displacement lightning bolt generator with recursive branching.
 * Pure Kotlin with zero external libraries; used by both the 60fps Compose Canvas and
 * the static transparent RemoteViews heading renderer.
 */
object DoomLightningGenerator {

  fun generateBolt(
    startX: Float,
    startY: Float,
    endX: Float,
    endY: Float,
    displacement: Float = 36f,
    generations: Int = 5,
    branchChance: Float = 0.34f,
    maxBranchDepth: Int = 2,
    random: Random = Random.Default,
  ): List<LightningSegment> {
    val result = mutableListOf<LightningSegment>()
    generateTrunk(
      startX = startX,
      startY = startY,
      endX = endX,
      endY = endY,
      initialDisplacement = displacement,
      generations = generations.coerceIn(1, 6),
      branchChance = branchChance.coerceIn(0f, 1f),
      depth = 0,
      maxBranchDepth = maxBranchDepth,
      intensity = 1f,
      random = random,
      output = result,
    )
    return result
  }

  private fun generateTrunk(
    startX: Float,
    startY: Float,
    endX: Float,
    endY: Float,
    initialDisplacement: Float,
    generations: Int,
    branchChance: Float,
    depth: Int,
    maxBranchDepth: Int,
    intensity: Float,
    random: Random,
    output: MutableList<LightningSegment>,
  ) {
    var segments = listOf(LightningSegment(startX, startY, endX, endY, depth, intensity))
    var currentOffset = initialDisplacement

    for (gen in 0 until generations) {
      val subdivided = ArrayList<LightningSegment>(segments.size * 2)
      for (seg in segments) {
        val midX = (seg.x1 + seg.x2) * 0.5f
        val midY = (seg.y1 + seg.y2) * 0.5f

        val dx = seg.x2 - seg.x1
        val dy = seg.y2 - seg.y1
        val length = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)

        // Perpendicular unit normal
        val nx = -dy / length
        val ny = dx / length
        val jitter = (random.nextFloat() * 2f - 1f) * currentOffset

        val displacedX = midX + nx * jitter
        val displacedY = midY + ny * jitter

        subdivided.add(LightningSegment(seg.x1, seg.y1, displacedX, displacedY, depth, intensity))
        subdivided.add(LightningSegment(displacedX, displacedY, seg.x2, seg.y2, depth, intensity))

        // Spawn jagged offshoot branch from midpoint during early/mid generations
        if (depth < maxBranchDepth && gen in 1..(generations - 2) && random.nextFloat() < branchChance) {
          val baseAngle = atan2(dy.toDouble(), dx.toDouble())
          val spread = (if (random.nextBoolean()) 1.0 else -1.0) * (0.35 + random.nextDouble() * 0.55)
          val branchAngle = baseAngle + spread
          val branchLength = length * (0.45f + random.nextFloat() * 0.45f)
          val branchEndX = displacedX + (cos(branchAngle) * branchLength).toFloat()
          val branchEndY = displacedY + (sin(branchAngle) * branchLength).toFloat()

          generateTrunk(
            startX = displacedX,
            startY = displacedY,
            endX = branchEndX,
            endY = branchEndY,
            initialDisplacement = currentOffset * 0.65f,
            generations = (generations - gen - 1).coerceAtLeast(1),
            branchChance = branchChance * 0.5f,
            depth = depth + 1,
            maxBranchDepth = maxBranchDepth,
            intensity = intensity * 0.62f,
            random = random,
            output = output,
          )
        }
      }
      segments = subdivided
      currentOffset *= 0.52f
    }

    output.addAll(segments)
  }
}
