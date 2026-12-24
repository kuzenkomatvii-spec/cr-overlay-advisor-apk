package com.example.croverlay
import java.util.ArrayDeque

data class MoveSuggestion(val title: String, val lane: String, val confidence: Float, val tapX: Float, val tapY: Float)
data class AdvisorSnapshot(
    val enemyElixir: Float, val myElixir: Int, val elixirAdvantage: Float,
    val isDoubleElixir: Boolean, val isPaused: Boolean, val recentCosts: List<Int>, val suggestion: MoveSuggestion
)

class ElixirAdvisorEngine {
    private val lock = Any()
    private var lastTickMs = 0L
    private var enemyElixir = 5.0f
    private var myElixir = 6
    private var isDoubleElixir = false
    private var isPaused = false
    private val recentCosts = ArrayDeque<Int>(8)

    fun setDoubleElixir(enabled: Boolean) = synchronized(lock) { isDoubleElixir = enabled }
    fun setPaused(paused: Boolean) = synchronized(lock) { isPaused = paused; lastTickMs = 0L }
    fun setMyElixir(value: Int) = synchronized(lock) { myElixir = value.coerceIn(0, 10) }
    fun resetMatch(initialEnemy: Float = 5.0f, initialMine: Int = 6) = synchronized(lock) {
        enemyElixir = initialEnemy.coerceIn(0f, 10f); myElixir = initialMine.coerceIn(0, 10)
        isDoubleElixir = false; isPaused = false; lastTickMs = 0L; recentCosts.clear()
    }
    fun tick(nowMs: Long): AdvisorSnapshot = synchronized(lock) {
        if (!isPaused) {
            if (lastTickMs == 0L) lastTickMs = nowMs
            else if (nowMs > lastTickMs) {
                val dt = ((nowMs - lastTickMs).coerceAtMost(5_000L)) / 1000f
                val rate = if (isDoubleElixir) 1f / 1.4f else 1f / 2.8f
                enemyElixir = (enemyElixir + dt * rate).coerceIn(0f, 10f)
                lastTickMs = nowMs
            }
        }
        snapshotLocked()
    }
    fun recordEnemyCard(cost: Int): AdvisorSnapshot = synchronized(lock) {
        val c = cost.coerceIn(1, 10)
        enemyElixir = (enemyElixir - c).coerceIn(0f, 10f)
        if (recentCosts.size == 8) recentCosts.removeFirst()
        recentCosts.addLast(c)
        snapshotLocked()
    }
    private fun snapshotLocked(): AdvisorSnapshot {
        val adv = myElixir - enemyElixir
        val sug = when {
            adv >= 3.5f && myElixir >= 7 -> MoveSuggestion("Opposite lane pressure", "Right Lane", 0.80f, 0.74f, 0.56f)
            enemyElixir >= 8.5f -> MoveSuggestion("Hold for defense", "Center", 0.75f, 0.50f, 0.70f)
            myElixir >= 4 -> MoveSuggestion("Tower defense + counter", "Left Lane", 0.67f, 0.28f, 0.68f)
            else -> MoveSuggestion("Cycle / bank elixir", "Hold", 0.55f, 0.50f, 0.85f)
        }
        return AdvisorSnapshot(enemyElixir, myElixir, adv, isDoubleElixir, isPaused, recentCosts.toList(), sug)
    }
}
