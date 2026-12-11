package com.example.ulartangga

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class GameActivity : Activity() {

    private lateinit var store: PunishmentStore
    private lateinit var board: BoardView
    private lateinit var dice: DiceView
    private lateinit var rollButton: Button
    private lateinit var status: TextView
    private val chips = mutableListOf<TextView>()
    private lateinit var names: List<String>

    private var current = 0
    private var busy = false
    private val rng = java.util.Random()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = PunishmentStore(this)
        names = intent.getStringArrayExtra("names")?.toList() ?: listOf("Pemain 1", "Pemain 2")

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = appBackground()
            setPadding(dp(8), dp(12), dp(8), dp(8))
        }

        // baris pemain
        val chipRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (i in names.indices) {
            val chip = TextView(this).apply {
                gravity = Gravity.CENTER
                textSize = 12f
                setPadding(dp(4), dp(6), dp(4), dp(6))
            }
            chips.add(chip)
            chipRow.addView(
                chip,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(dp(3), 0, dp(3), 0)
                }
            )
        }
        root.addView(chipRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // papan
        board = BoardView(this).apply {
            setPlayers(names.size)
            punishmentCells = store.filledCells()
            onCellTap = { cell -> showCellInfo(cell) }
            onCellLongPress = { cell -> editCell(cell) }
        }
        root.addView(
            board,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = dp(8) }
        )

        // dadu + tombol kocok
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        dice = DiceView(this)
        controls.addView(dice, LinearLayout.LayoutParams(dp(76), dp(76)))
        rollButton = styledButton("KOCOK DADU", Color.parseColor("#2E7D32")).apply {
            textSize = 18f
            setOnClickListener { onRoll() }
        }
        controls.addView(
            rollButton,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(12) }
        )
        root.addView(
            controls,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = dp(6) }
        )

        status = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 14f
            gravity = Gravity.CENTER
            minLines = 2
            setPadding(dp(8), dp(6), dp(8), dp(6))
        }
        root.addView(status, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // tombol bawah
        val bottom = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val editBtn = styledButton("Edit hukuman", Color.parseColor("#F57C00")).apply {
            textSize = 14f
            setOnClickListener {
                startActivity(Intent(this@GameActivity, PunishmentEditorActivity::class.java))
            }
        }
        val menuBtn = styledButton("Menu", Color.parseColor("#546E7A")).apply {
            textSize = 14f
            setOnClickListener { confirmExit() }
        }
        val lp = { LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(dp(4), 0, dp(4), 0) } }
        bottom.addView(editBtn, lp())
        bottom.addView(menuBtn, lp())
        root.addView(bottom, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        setContentView(root)
        say("Giliran ${names[0]}: dapatkan angka 6 untuk memulai!")
        refreshChips()
    }

    override fun onResume() {
        super.onResume()
        // hukuman bisa diubah dari layar editor
        board.punishmentCells = store.filledCells()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        confirmExit()
    }

    // ------------------------------------------------------------------ alur giliran

    private fun onRoll() {
        if (busy) return
        busy = true
        rollButton.isEnabled = false
        val result = rng.nextInt(6) + 1
        dice.roll(result) { afterRoll(result) }
    }

    private fun afterRoll(v: Int) {
        val p = current
        val pos = board.positions[p]

        if (pos == 0) {
            if (v == 6) {
                say("${names[p]} dapat 6! Bidak keluar ke kotak 1.")
                board.animateMove(p, listOf(1), 450, true) { arrived(p, v) }
            } else {
                say("${names[p]} dapat $v. Harus angka 6 dulu untuk mulai.")
                endTurn(extra = false)
            }
            return
        }

        val target = pos + v
        if (target > 100) {
            say("${names[p]} dapat $v, tapi harus pas di kotak 100. Tetap di kotak $pos.")
            endTurn(extra = false)
            return
        }

        say("${names[p]} dapat $v: kotak $pos ke $target.")
        board.animateMove(p, (pos + 1..target).toList(), 230, true) { arrived(p, v) }
    }

    private fun arrived(p: Int, v: Int) {
        val pos = board.positions[p]
        if (pos == 100) {
            win(p)
            return
        }
        val dest = BoardConfig.jump(pos)
        if (dest != pos) {
            say(if (dest > pos) "Tangga! ${names[p]} naik ke kotak $dest." else "Ada ular! ${names[p]} turun ke kotak $dest.")
            board.animateMove(p, listOf(dest), 900, false) { afterLanding(p, v) }
        } else {
            afterLanding(p, v)
        }
        refreshChips()
    }

    private fun afterLanding(p: Int, v: Int) {
        refreshChips()
        val pos = board.positions[p]
        if (pos == 100) {
            win(p)
            return
        }
        val punishment = if (BoardConfig.isLocked(pos)) "" else store.get(pos)
        if (punishment.isNotBlank()) {
            AlertDialog.Builder(this)
                .setTitle("Hukuman untuk ${names[p]}")
                .setMessage("Kotak $pos:\n\n$punishment")
                .setCancelable(false)
                .setPositiveButton("Sudah dilakukan") { _, _ -> endTurn(extra = v == 6) }
                .show()
        } else {
            endTurn(extra = v == 6)
        }
    }

    private fun endTurn(extra: Boolean) {
        if (extra) {
            say("${status.text}\n${names[current]} dapat 6: main sekali lagi!")
        } else {
            current = (current + 1) % names.size
            if (board.positions[current] == 0) {
                say("${status.text}\nGiliran ${names[current]} (butuh angka 6).")
            } else {
                say("${status.text}\nGiliran ${names[current]}.")
            }
        }
        refreshChips()
        busy = false
        rollButton.isEnabled = true
    }

    private fun win(p: Int) {
        refreshChips()
        AlertDialog.Builder(this)
            .setTitle("Selesai!")
            .setMessage("${names[p]} sampai di kotak 100 dan menang!")
            .setCancelable(false)
            .setPositiveButton("Main lagi") { _, _ -> recreate() }
            .setNegativeButton("Menu") { _, _ -> finish() }
            .show()
    }

    // ------------------------------------------------------------------ UI bantu

    private fun say(text: String) {
        status.text = text
    }

    private fun refreshChips() {
        for (i in names.indices) {
            val pos = board.positions[i]
            val where = if (pos == 0) "Start" else "Kotak $pos"
            val isCurrent = i == current
            chips[i].text = "${names[i]}\n$where"
            chips[i].setTextColor(if (isCurrent) Color.WHITE else Color.parseColor("#37474F"))
            chips[i].typeface = if (isCurrent) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            chips[i].background = roundBg(
                if (isCurrent) BoardView.PLAYER_COLORS[i] else Color.parseColor("#ECEFF1"),
                12,
                BoardView.PLAYER_COLORS[i]
            )
        }
    }

    private fun showCellInfo(cell: Int) {
        val msg = when {
            BoardConfig.ladders.containsKey(cell) -> "Kotak $cell: tangga naik ke ${BoardConfig.ladders[cell]}"
            BoardConfig.snakes.containsKey(cell) -> "Kotak $cell: kepala ular, turun ke ${BoardConfig.snakes[cell]}"
            BoardConfig.isLocked(cell) -> "Kotak $cell: bagian ular/tangga (tidak ada hukuman)"
            store.get(cell).isBlank() -> "Kotak $cell: belum ada hukuman (tahan lama untuk mengisi)"
            else -> "Kotak $cell: ${store.get(cell)}"
        }
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    private fun editCell(cell: Int) {
        if (BoardConfig.isLocked(cell)) {
            Toast.makeText(this, "Kotak $cell terhubung ke ular/tangga, tidak bisa diberi hukuman", Toast.LENGTH_SHORT).show()
            return
        }
        PunishmentStore.showEditDialog(this, store, cell) {
            board.punishmentCells = store.filledCells()
        }
    }

    private fun confirmExit() {
        AlertDialog.Builder(this)
            .setTitle("Kembali ke menu?")
            .setMessage("Permainan yang sedang berjalan akan berakhir.")
            .setPositiveButton("Ya") { _, _ -> finish() }
            .setNegativeButton("Lanjut main", null)
            .show()
    }
}
