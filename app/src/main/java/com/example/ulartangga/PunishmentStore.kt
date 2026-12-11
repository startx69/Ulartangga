package com.example.ulartangga

import android.app.AlertDialog
import android.content.Context
import android.text.InputType
import android.widget.EditText
import android.widget.FrameLayout

/** Menyimpan teks hukuman per kotak (1..100) di penyimpanan lokal perangkat. */
class PunishmentStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("hukuman_kotak", Context.MODE_PRIVATE)

    fun get(cell: Int): String = prefs.getString("c$cell", "") ?: ""

    fun set(cell: Int, text: String) {
        if (BoardConfig.isLocked(cell)) return // kotak ular/tangga tidak boleh punya hukuman
        prefs.edit().putString("c$cell", text.trim()).apply()
    }

    /** Nomor kotak yang sudah diisi hukuman. */
    fun filledCells(): Set<Int> =
        (1..100).filter { !BoardConfig.isLocked(it) && get(it).isNotBlank() }.toSet()

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    /** Isi contoh hukuman ke kotak kosong (tidak menimpa yang sudah ada). */
    fun fillSamples() {
        val samples = listOf(
            "Push-up 5 kali", "Nyanyikan satu lagu", "Tirukan suara hewan", "Joget 10 detik",
            "Minum segelas air", "Ceritakan satu rahasia kecil", "Bicara dengan logat daerah sampai giliran berikutnya",
            "Puji pemain di sebelah kananmu", "Tahan tawa selama 15 detik", "Sebutkan 5 nama buah dalam 5 detik",
            "Berdiri dengan satu kaki selama 20 detik", "Peragakan gaya model catwalk", "Tirukan gaya bicara presenter berita",
            "Ceritakan pengalaman paling memalukan", "Lompat di tempat 10 kali", "Bicara tanpa menyebut kata 'aku' sampai giliran berikutnya"
        )
        val rng = java.util.Random()
        val empty = (1..100).filter { !BoardConfig.isLocked(it) && get(it).isBlank() }.shuffled(rng)
        val editor = prefs.edit()
        empty.take(30).forEach { editor.putString("c$it", samples[rng.nextInt(samples.size)]) }
        editor.apply()
    }

    companion object {
        /** Dialog untuk mengubah hukuman satu kotak. */
        fun showEditDialog(ctx: Context, store: PunishmentStore, cell: Int, onSaved: () -> Unit) {
            if (BoardConfig.isLocked(cell)) return
            val input = EditText(ctx).apply {
                setText(store.get(cell))
                hint = "Tulis hukuman untuk kotak ini..."
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                    InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                minLines = 2
                setSelection(text.length)
            }
            val pad = ctx.dp(20)
            val box = FrameLayout(ctx).apply {
                setPadding(pad, ctx.dp(8), pad, 0)
                addView(input)
            }
            AlertDialog.Builder(ctx)
                .setTitle("Hukuman kotak $cell")
                .setView(box)
                .setPositiveButton("Simpan") { _, _ ->
                    store.set(cell, input.text.toString())
                    onSaved()
                }
                .setNeutralButton("Kosongkan") { _, _ ->
                    store.set(cell, "")
                    onSaved()
                }
                .setNegativeButton("Batal", null)
                .show()
        }
    }
}
