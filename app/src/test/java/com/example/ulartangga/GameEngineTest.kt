package com.example.ulartangga

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameEngineTest {

    @Test
    fun boardLayoutIsConsistent() {
        // Tidak ada kotak yang sekaligus kepala ular dan kaki tangga.
        assertTrue(GameEngine.LADDERS.keys.intersect(GameEngine.SNAKES.keys).isEmpty())
        // Ujung ular/tangga tidak boleh langsung memicu ular/tangga lain (tidak ada rantai).
        val ends = GameEngine.LADDERS.values + GameEngine.SNAKES.values
        assertTrue(ends.none { GameEngine.JUMPS.containsKey(it) })
        // Tangga selalu naik, ular selalu turun.
        assertTrue(GameEngine.LADDERS.all { (from, to) -> to > from })
        assertTrue(GameEngine.SNAKES.all { (from, to) -> to < from })
        // Semua kotak ada di dalam papan.
        assertTrue(GameEngine.JUMPS.keys.all { it in 1 until GameEngine.BOARD_SIZE })
    }

    @Test
    fun normalMoveAdvancesAndPassesTurn() {
        val engine = GameEngine(2)
        val result = engine.applyRoll(2)
        // Pion melewati kotak 1 (kaki tangga) tapi hanya mendarat di kotak 2, jadi tidak naik.
        assertEquals(listOf(1, 2), result.path)
        assertEquals(2, result.to)
        assertEquals(2, engine.positions[0])
        assertEquals(1, engine.currentPlayer)
        assertFalse(result.extraTurn)
    }

    @Test
    fun landingOnLadderClimbs() {
        val engine = GameEngine(2)
        val result = engine.applyRoll(1)
        assertNotNull(result.jump)
        assertEquals(JumpType.LADDER, result.jump!!.type)
        assertEquals(38, result.to)
        assertEquals(38, engine.positions[0])
    }

    @Test
    fun landingOnSnakeSlides() {
        val engine = GameEngine(2)
        engine.positions[0] = 10
        // 10 + 6 = 16 -> kepala ular ke 6, tapi 6 memberi giliran tambahan.
        val result = engine.applyRoll(6)
        assertEquals(JumpType.SNAKE, result.jump!!.type)
        assertEquals(6, result.to)
        assertEquals(6, engine.positions[0])
        assertTrue(result.extraTurn)
        assertEquals(0, engine.currentPlayer)
    }

    @Test
    fun rollingSixGivesExtraTurn() {
        val engine = GameEngine(3)
        val result = engine.applyRoll(6)
        assertTrue(result.extraTurn)
        assertEquals(0, engine.currentPlayer)
        assertEquals(6, engine.positions[0])
    }

    @Test
    fun overshootKeepsPawnInPlaceAndPassesTurn() {
        val engine = GameEngine(2)
        engine.positions[0] = 97
        val result = engine.applyRoll(5)
        assertTrue(result.overshoot)
        assertTrue(result.path.isEmpty())
        assertEquals(97, engine.positions[0])
        assertEquals(1, engine.currentPlayer)
        assertFalse(result.extraTurn)
    }

    @Test
    fun exactRollToHundredWins() {
        val engine = GameEngine(2)
        engine.positions[0] = 94
        val result = engine.applyRoll(6)
        assertTrue(result.won)
        assertFalse(result.extraTurn)
        assertEquals(100, engine.positions[0])
        assertEquals(0, engine.winner)
        assertTrue(engine.isFinished)
    }

    @Test(expected = IllegalStateException::class)
    fun cannotRollAfterGameFinished() {
        val engine = GameEngine(2)
        engine.positions[0] = 99
        engine.applyRoll(1)
        engine.applyRoll(1)
    }

    @Test
    fun turnsWrapAroundAllPlayers() {
        val engine = GameEngine(4)
        repeat(4) { engine.applyRoll(2) }
        assertEquals(0, engine.currentPlayer)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidPlayerCount() {
        GameEngine(1)
    }

    @Test
    fun randomGamesAlwaysFinish() {
        repeat(200) { seed ->
            val engine = GameEngine(4, Random(seed))
            var turns = 0
            while (!engine.isFinished) {
                engine.applyRoll(engine.rollDice())
                turns++
                assertTrue("Permainan tidak selesai (seed $seed)", turns < 20_000)
            }
            assertTrue(engine.winner in 0..3)
            assertEquals(100, engine.positions[engine.winner])
        }
    }
}
