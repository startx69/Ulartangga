package com.example.ulartangga

/**
 * Posisi ular dan tangga. Ubah angka di sini kalau ingin papan yang berbeda.
 *
 * Syarat: tidak ada angka yang dipakai dua kali (satu kotak hanya boleh jadi
 * pangkal/ujung dari satu ular ATAU satu tangga), dan kotak 100 tidak dipakai.
 */
object BoardConfig {
    /** tangga: kotak bawah -> kotak atas */
    val ladders: Map<Int, Int> = mapOf(
        3 to 22, 5 to 8, 11 to 26, 20 to 29, 27 to 56,
        36 to 44, 51 to 67, 71 to 91, 80 to 99
    )

    /** ular: kotak kepala -> kotak ekor */
    val snakes: Map<Int, Int> = mapOf(
        17 to 7, 49 to 30, 54 to 34, 62 to 19, 64 to 60,
        87 to 24, 93 to 73, 95 to 75, 98 to 78
    )

    /** Semua kotak yang terhubung ke ular/tangga (awal maupun akhir). Tidak bisa diberi hukuman. */
    val lockedCells: Set<Int> =
        (ladders.keys + ladders.values + snakes.keys + snakes.values).toSet()

    fun isLocked(cell: Int): Boolean = cell in lockedCells

    fun isLadderCell(cell: Int): Boolean = cell in ladders.keys || cell in ladders.values

    fun isSnakeCell(cell: Int): Boolean = cell in snakes.keys || cell in snakes.values

    /** Kotak tujuan setelah mendarat di [cell] (naik tangga / turun ular), atau [cell] sendiri. */
    fun jump(cell: Int): Int = ladders[cell] ?: snakes[cell] ?: cell
}
