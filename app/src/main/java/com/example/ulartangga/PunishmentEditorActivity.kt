package com.example.ulartangga

import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Layar untuk menulis, mengubah, dan menghapus teks hukuman tiap kotak 1..100. */
class PunishmentEditorActivity : AppCompatActivity() {

    private lateinit var store: PunishmentStore
    private lateinit var adapter: SquareAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_editor)
        setupEdgeToEdge(findViewById(R.id.root))

        store = PunishmentStore(this)
        adapter = SquareAdapter()

        val list = findViewById<ListView>(R.id.list)
        list.adapter = adapter
        list.setOnItemClickListener { _, _, position, _ -> editSquare(position + 1) }

        findViewById<View>(R.id.fillButton).setOnClickListener { confirmFillSamples() }
        findViewById<View>(R.id.clearButton).setOnClickListener { confirmClearAll() }
    }

    private fun editSquare(square: Int) {
        val input = EditText(this).apply {
            setText(store.get(square))
            setSelection(text.length)
            hint = getString(R.string.editor_hint)
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            minLines = 2
            maxLines = 5
            filters = arrayOf(InputFilter.LengthFilter(MAX_LENGTH))
        }
        val padding = (24 * resources.displayMetrics.density).toInt()
        val container = FrameLayout(this).apply {
            setPadding(padding, padding / 2, padding, 0)
            addView(
                input,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ),
            )
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.editor_square_title, square))
            .setView(container)
            .setPositiveButton(R.string.editor_save) { _, _ ->
                store.set(square, input.text.toString())
                adapter.notifyDataSetChanged()
            }
            .setNeutralButton(R.string.editor_delete) { _, _ ->
                store.set(square, "")
                adapter.notifyDataSetChanged()
            }
            .setNegativeButton(R.string.editor_cancel, null)
            .show()
    }

    private fun confirmFillSamples() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.editor_fill_title)
            .setMessage(R.string.editor_fill_message)
            .setPositiveButton(R.string.editor_fill_yes) { _, _ ->
                store.fillSamples()
                adapter.notifyDataSetChanged()
            }
            .setNegativeButton(R.string.editor_cancel, null)
            .show()
    }

    private fun confirmClearAll() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.editor_clear_title)
            .setMessage(R.string.editor_clear_message)
            .setPositiveButton(R.string.editor_clear_yes) { _, _ ->
                store.clearAll()
                adapter.notifyDataSetChanged()
            }
            .setNegativeButton(R.string.editor_cancel, null)
            .show()
    }

    private inner class SquareAdapter : BaseAdapter() {
        override fun getCount(): Int = GameEngine.BOARD_SIZE

        override fun getItem(position: Int): Any = position + 1

        override fun getItemId(position: Int): Long = (position + 1).toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: layoutInflater.inflate(R.layout.item_square, parent, false)
            val square = position + 1
            val number = view.findViewById<TextView>(R.id.sqNumber)
            val body = view.findViewById<TextView>(R.id.sqText)
            val note = view.findViewById<TextView>(R.id.sqNote)

            number.text = square.toString()

            val text = store.get(square)
            if (text.isEmpty()) {
                body.text = getString(R.string.editor_empty)
                body.setTextColor(getColor(R.color.text_secondary))
            } else {
                body.text = text
                body.setTextColor(getColor(R.color.text_primary))
            }

            val jump = GameEngine.JUMPS[square]
            val noteText: String? = when {
                square == GameEngine.BOARD_SIZE -> getString(R.string.editor_note_finish)
                jump == null -> null
                jump.type == JumpType.LADDER -> getString(R.string.editor_note_ladder, jump.to)
                else -> getString(R.string.editor_note_snake, jump.to)
            }
            note.text = noteText
            note.visibility = if (noteText == null) View.GONE else View.VISIBLE

            return view
        }
    }

    private companion object {
        const val MAX_LENGTH = 200
    }
}
