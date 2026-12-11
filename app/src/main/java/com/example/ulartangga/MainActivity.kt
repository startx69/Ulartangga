package com.example.ulartangga

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView

class MainActivity : Activity() {

    private var playerCount = 2
    private val nameInputs = mutableListOf<EditText>()
    private val countButtons = mutableListOf<Button>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(40), dp(24), dp(32))
        }

        root.addView(label("ULAR TANGGA", 36f, Color.WHITE, true))
        root.addView(label("Main bareng di satu HP - tanpa internet", 14f, Color.parseColor("#E1BEE7")).apply {
            setPadding(0, dp(4), 0, dp(24))
        })

        // kartu pengaturan
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg(Color.WHITE, 20)
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        card.addView(label("Jumlah pemain", 16f, Color.parseColor("#37474F"), true).apply {
            gravity = Gravity.START
        })

        val countRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(10), 0, dp(10))
        }
        for (n in 2..4) {
            val b = styledButton("$n", Color.GRAY).apply {
                setOnClickListener { setCount(n) }
            }
            countButtons.add(b)
            countRow.addView(
                b,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(dp(4), 0, dp(4), 0)
                }
            )
        }
        card.addView(countRow)

        for (i in 0 until 4) {
            val e = EditText(this).apply {
                hint = "Nama pemain ${i + 1}"
                setSingleLine()
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
                setTextColor(Color.parseColor("#263238"))
                setHintTextColor(Color.GRAY)
                // penanda warna bidak di sisi kiri kolom nama
                background = roundBg(Color.parseColor("#F5F5F5"), 12, BoardView.PLAYER_COLORS[i])
                setPadding(dp(14), dp(10), dp(14), dp(10))
            }
            nameInputs.add(e)
            card.addView(
                e,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8) }
            )
        }
        root.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val start = styledButton("MULAI MAIN", Color.parseColor("#2E7D32")).apply {
            textSize = 20f
            setOnClickListener { startGame() }
        }
        root.addView(
            start,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = dp(20) }
        )

        val edit = styledButton("Edit hukuman kotak", Color.parseColor("#F57C00")).apply {
            setOnClickListener { startActivity(Intent(this@MainActivity, PunishmentEditorActivity::class.java)) }
        }
        root.addView(
            edit,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = dp(10) }
        )

        root.addView(
            label(
                "Aturan: dapatkan angka 6 di dadu untuk mengeluarkan bidak dari area start. " +
                    "Angka 6 memberi giliran tambahan. Harus tepat di kotak 100 untuk menang. " +
                    "Kotak bertanda ! punya hukuman.",
                12.5f, Color.parseColor("#E1BEE7")
            ).apply { setPadding(dp(8), dp(20), dp(8), 0) }
        )

        setContentView(ScrollView(this).apply {
            background = appBackground()
            isFillViewport = true
            addView(root)
        })

        setCount(2)
    }

    private fun setCount(n: Int) {
        playerCount = n
        countButtons.forEachIndexed { index, b ->
            val selected = index + 2 == n
            b.background = roundBg(if (selected) Color.parseColor("#3949AB") else Color.parseColor("#B0BEC5"), 12)
        }
        nameInputs.forEachIndexed { index, e ->
            e.visibility = if (index < n) android.view.View.VISIBLE else android.view.View.GONE
        }
    }

    private fun startGame() {
        val names = (0 until playerCount).map { i ->
            nameInputs[i].text.toString().trim().ifEmpty { "Pemain ${i + 1}" }
        }
        startActivity(Intent(this, GameActivity::class.java).putExtra("names", names.toTypedArray()))
    }
}
