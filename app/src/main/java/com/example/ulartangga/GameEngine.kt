package com.example.ulartangga

import kotlin.random.Random

enum class JumpType { LADDER, SNAKE }

/** Satu ular atau tangga: pion yang mendarat di [from] langsung pindah ke [to]. */
data class Jump(val type: JumpType, val from: Int, val to: Int)

/** Hasil satu lemparan dadu untuk satu pemain. */
data class MoveResult(
    val player: Int,
    val roll: Int,
    /** Kotak asal (0 = belum masuk papan). */
    val from: Int,
    /** Kotak yang dilewati pion satu per satu. Kosong jika lemparan melebihi kotak 100. */
    val path: List<Int>,
    /** Kotak akhir setelah ular/tangga (jika ada). */
    val to: Int,
    val jump: Jump?,
    /** True jika angka dadu melebihi sisa langkah menuju kotak 100, sehingga pion diam. */
    val overshoot: Boolean,
    val extraTurn: Boolean,
    val won: Boolean,
)

/**
 * Logika permainan ular tangga tanpa ketergantungan pada Android,
 * sehingga mudah diuji.
 *
 * Aturan:
 * - Papan 100 kotak, semua pion mulai dari kotak 0 (di luar papan).
 * - Pion harus mendarat tepat di kotak 100; lemparan yang kelebihan tidak menggerakkan pion.
 * - Dadu 6 memberi giliran tambahan (kecuali lemparan itu memenangkan permainan).
 */
class GameEngine(
    val playerCount: Int,
    private val random: Random = Random.Default,
) {
    init {
        require(playerCount in MIN_PLAYERS..MAX_PLAYERS) {
            "Jumlah pemain harus $MIN_PLAYERS sampai $MAX_PLAYERS"
        }
    }

    /** Posisi tiap pemain. */
    val positions = IntArray(playerCount)

    var currentPlayer = 0
        private set

    /** Indeks pemenang, atau -1 jika permainan belum selesai. */
    var winner = -1
        private set

    val isFinished: Boolean get() = winner >= 0

    fun rollDice(): Int = random.nextInt(1, 7)

    /** Menjalankan lemparan [roll] untuk pemain yang sedang giliran. */
    fun applyRoll(roll: Int): MoveResult {
        check(!isFinished) { "Permainan sudah selesai" }
        require(roll in 1..6) { "Angka dadu harus 1 sampai 6" }

        val player = currentPlayer
        val from = positions[player]
        val target = from + roll

        if (target > BOARD_SIZE) {
            nextPlayer()
            return MoveResult(
                player = player, roll = roll, from = from,
                path = emptyList(), to = from, jump = null,
                overshoot = true, extraTurn = false, won = false,
            )
        }

        val path = ((from + 1)..target).toList()
        val jump = JUMPS[target]
        val end = jump?.to ?: target
        positions[player] = end

        val won = end == BOARD_SIZE
        val extraTurn = roll == 6 && !won
        if (won) {
            winner = player
        } else if (!extraTurn) {
            nextPlayer()
        }

        return MoveResult(
            player = player, roll = roll, from = from,
            path = path, to = end, jump = jump,
            overshoot = false, extraTurn = extraTurn, won = won,
        )
    }

    private fun nextPlayer() {
        currentPlayer = (currentPlayer + 1) % playerCount
    }

    companion object {
        const val BOARD_SIZE = 100
        const val MIN_PLAYERS = 2
        const val MAX_PLAYERS = 4

        /** Kaki tangga -> ujung atas tangga. */
        val LADDERS: Map<Int, Int> = mapOf(
            1 to 38, 4 to 14, 9 to 31, 21 to 42, 28 to 84,
            36 to 44, 51 to 67, 71 to 91, 80 to 99,
        )

        /** Kepala ular -> ujung ekor. */
        val SNAKES: Map<Int, Int> = mapOf(
            16 to 6, 47 to 26, 49 to 11, 56 to 53, 62 to 19,
            64 to 60, 87 to 24, 93 to 73, 95 to 75, 98 to 78,
        )

        val JUMPS: Map<Int, Jump> = buildMap {
            LADDERS.forEach { (from, to) -> put(from, Jump(JumpType.LADDER, from, to)) }
            SNAKES.forEach { (from, to) -> put(from, Jump(JumpType.SNAKE, from, to)) }
        }
    }
}
