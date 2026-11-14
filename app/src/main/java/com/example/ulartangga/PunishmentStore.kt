package com.example.ulartangga

import android.content.Context

/**
 * Menyimpan teks hukuman untuk tiap kotak (1..100) di SharedPreferences,
 * sehingga tetap ada setelah aplikasi ditutup dan tidak butuh internet.
 */
class PunishmentStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Teks hukuman untuk [square], atau string kosong jika belum diisi. */
    fun get(square: Int): String = prefs.getString(key(square), "") ?: ""

    /** Menyimpan [text] untuk [square]. Teks kosong menghapus hukumannya. */
    fun set(square: Int, text: String) {
        val clean = text.trim()
        prefs.edit().apply {
            if (clean.isEmpty()) remove(key(square)) else putString(key(square), clean)
        }.apply()
    }

    /** Kumpulan nomor kotak yang sudah punya hukuman. */
    fun filledSquares(): Set<Int> =
        (1..GameEngine.BOARD_SIZE).filter { get(it).isNotEmpty() }.toSet()

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    /** Mengisi kotak yang masih kosong dengan hukuman contoh. Kotak yang sudah diisi tidak diubah. */
    fun fillSamples() {
        val samples = appContext.resources.getStringArray(R.array.sample_punishments)
        if (samples.isEmpty()) return
        val editor = prefs.edit()
        for (square in 1..GameEngine.BOARD_SIZE) {
            if (get(square).isEmpty()) {
                editor.putString(key(square), samples[(square - 1) % samples.size])
            }
        }
        editor.apply()
    }

    private fun key(square: Int) = "square_$square"

    private companion object {
        const val PREFS_NAME = "punishments"
    }
}
