package com.example.ulartangga

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast

/** Daftar kotak 1..100. Ketuk kotak untuk mengisi / mengubah hukuman. */
class PunishmentEditorActivity : Activity() {

    private lateinit var store: PunishmentStore
    private lateinit var adapter: CellAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = PunishmentStore(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = appBackground()
            setPadding(dp(12), dp(16), dp(12), dp(8))
        }

        root.addView(label("Edit Hukuman Kotak", 24f, Color.WHITE, true))
        root.addView(
            label(
                "Ketuk kotak untuk menulis hukuman. Kotak ular/tangga (abu-abu) tidak bisa diisi.",
                12.5f, Color.parseColor("#E1BEE7")
            ).apply { setPadding(dp(8), dp(4), dp(8), dp(10)) }
        )

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val sample = styledButton("Isi contoh", Color.parseColor("#00897B")).apply {
            textSize = 14f
            setOnClickListener {
                store.fillSamples()
                adapter.notifyDataSetChanged()
                Toast.makeText(this@PunishmentEditorActivity, "Contoh hukuman ditambahkan ke kotak kosong", Toast.LENGTH_SHORT).show()
            }
        }
        val clear = styledButton("Hapus semua", Color.parseColor("#C62828")).apply {
            textSize = 14f
            setOnClickListener {
                AlertDialog.Builder(this@PunishmentEditorActivity)
                    .setTitle("Hapus semua hukuman?")
                    .setMessage("Semua teks hukuman di 100 kotak akan dikosongkan.")
                    .setPositiveButton("Hapus") { _, _ ->
                        store.clearAll()
                        adapter.notifyDataSetChanged()
                    }
                    .setNegativeButton("Batal", null)
                    .show()
            }
        }
        val lp = { LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(dp(4), 0, dp(4), 0) } }
        actions.addView(sample, lp())
        actions.addView(clear, lp())
        root.addView(actions, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        adapter = CellAdapter()
        val list = ListView(this).apply {
            this.adapter = this@PunishmentEditorActivity.adapter
            divider = android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
            dividerHeight = dp(6)
            setPadding(0, dp(10), 0, 0)
            clipToPadding = false
            setOnItemClickListener { _, _, position, _ ->
                val cell = position + 1
                if (BoardConfig.isLocked(cell)) {
                    Toast.makeText(
                        this@PunishmentEditorActivity,
                        "Kotak $cell terhubung ke ular/tangga, tidak bisa diberi hukuman",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    PunishmentStore.showEditDialog(this@PunishmentEditorActivity, store, cell) {
                        this@PunishmentEditorActivity.adapter.notifyDataSetChanged()
                    }
                }
            }
        }
        root.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        setContentView(root)
    }

    private inner class CellAdapter : BaseAdapter() {
        override fun getCount() = 100
        override fun getItem(position: Int): Any = position + 1
        override fun getItemId(position: Int): Long = (position + 1).toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val cell = position + 1
            val locked = BoardConfig.isLocked(cell)
            val saved = store.get(cell)

            val row = LinearLayout(this@PunishmentEditorActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = roundBg(if (locked) Color.parseColor("#CFD8DC") else Color.WHITE, 12)
                setPadding(dp(10), dp(8), dp(10), dp(8))
                layoutParams = AbsListViewParams()
            }

            val badge = TextView(this@PunishmentEditorActivity).apply {
                text = cell.toString()
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                typeface = Typeface.DEFAULT_BOLD
                background = roundBg(if (locked) Color.parseColor("#78909C") else Color.parseColor("#3949AB"), 20)
            }
            row.addView(badge, LinearLayout.LayoutParams(dp(40), dp(40)))

            val desc = TextView(this@PunishmentEditorActivity).apply {
                textSize = 14f
                when {
                    locked -> {
                        text = if (BoardConfig.isLadderCell(cell)) "Tangga - tidak bisa diisi" else "Ular - tidak bisa diisi"
                        setTextColor(Color.parseColor("#607D8B"))
                    }
                    saved.isBlank() -> {
                        text = "(kosong - ketuk untuk mengisi)"
                        setTextColor(Color.parseColor("#9E9E9E"))
                    }
                    else -> {
                        text = saved
                        setTextColor(Color.parseColor("#263238"))
                    }
                }
            }
            row.addView(
                desc,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(12) }
            )
            return row
        }

        private fun AbsListViewParams(): android.widget.AbsListView.LayoutParams =
            android.widget.AbsListView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
    }
}
