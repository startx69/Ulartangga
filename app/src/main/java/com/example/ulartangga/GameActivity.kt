package com.example.ulartangga

import android.app.Dialog
import android.content.res.ColorStateList
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlin.random.Random

class GameActivity : AppCompatActivity() {

    private lateinit var engine: GameEngine
    private lateinit var store: PunishmentStore
    private lateinit var board: BoardView
    private lateinit var dice: DiceView
    private lateinit var rollButton: Button
    private lateinit var turnText: TextView
    private lateinit var turnDot: View
    private lateinit var messageText: TextView

    private val handler = Handler(Looper.getMainLooper())
    private var playerCount = 2
    private var busy = false
    private var activeDialog: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_game)
        setupEdgeToEdge(findViewById(R.id.root))

        playerCount = intent.getIntExtra(EXTRA_PLAYERS, 2)
            .coerceIn(GameEngine.MIN_PLAYERS, GameEngine.MAX_PLAYERS)
        store = PunishmentStore(this)

        board = findViewById(R.id.board)
        dice = findViewById(R.id.dice)
        rollButton = findViewById(R.id.rollButton)
        turnText = findViewById(R.id.turnText)
        turnDot = findViewById(R.id.turnDot)
        messageText = findViewById(R.id.messageText)

        board.setPlayerCount(playerCount)
        rollButton.setOnClickListener { onRollClicked() }
        findViewById<View>(R.id.restartButton).setOnClickListener { confirmRestart() }

        startNewGame()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        activeDialog?.dismiss()
        super.onDestroy()
    }

    private fun playerName(index: Int) = getString(R.string.player_name, index + 1)

    private fun startNewGame() {
        handler.removeCallbacksAndMessages(null)
        engine = GameEngine(playerCount)
        busy = false
        board.reset()
        board.punishmentSquares = store.filledSquares()
        dice.value = 1
        rollButton.isEnabled = true
        updateTurn()
        messageText.text = getString(R.string.msg_start, playerName(engine.currentPlayer))
    }

    private fun updateTurn() {
        val player = engine.currentPlayer
        val color = PlayerStyle.COLORS[player]
        turnText.text = getString(R.string.turn_format, playerName(player))
        turnDot.backgroundTintList = ColorStateList.valueOf(color)
        dice.accent = color
        board.activePlayer = player
    }

    private fun onRollClicked() {
        if (busy || engine.isFinished) return
        busy = true
        rollButton.isEnabled = false

        val finalValue = engine.rollDice()
        var ticks = 0
        val tick = object : Runnable {
            override fun run() {
                if (ticks < DICE_TICKS) {
                    dice.value = Random.nextInt(1, 7)
                    ticks++
                    handler.postDelayed(this, DICE_TICK_MS)
                } else {
                    dice.value = finalValue
                    onDiceSettled(finalValue)
                }
            }
        }
        handler.post(tick)
    }

    private fun onDiceSettled(roll: Int) {
        val result = engine.applyRoll(roll)
        board.animateMove(result) { onMoveFinished(result) }
    }

    private fun onMoveFinished(result: MoveResult) {
        messageText.text = describe(result)

        if (engine.isFinished) {
            busy = false
            showWinner(result.player)
            return
        }

        updateTurn()

        // Hukuman berlaku di kotak tempat pion berhenti (setelah ular/tangga).
        val punishment = if (result.overshoot) "" else store.get(result.to)
        if (punishment.isEmpty()) {
            busy = false
            rollButton.isEnabled = true
        } else {
            showPunishment(result, punishment)
        }
    }

    private fun describe(result: MoveResult): String {
        val name = playerName(result.player)
        val jump = result.jump
        val base = when {
            result.overshoot -> getString(R.string.msg_overshoot, name, result.roll)
            jump == null -> getString(R.string.msg_moved, name, result.roll, result.to)
            jump.type == JumpType.LADDER -> getString(R.string.msg_ladder, name, result.roll, jump.to)
            else -> getString(R.string.msg_snake, name, result.roll, jump.to)
        }
        return if (result.extraTurn) base + getString(R.string.msg_extra) else base
    }

    private fun showPunishment(result: MoveResult, text: String) {
        activeDialog = MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.punishment_title, playerName(result.player), result.to))
            .setMessage(text)
            .setCancelable(false)
            .setPositiveButton(R.string.punishment_done) { _, _ ->
                busy = false
                rollButton.isEnabled = true
            }
            .show()
    }

    private fun showWinner(player: Int) {
        activeDialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.win_title)
            .setMessage(getString(R.string.win_message, playerName(player)))
            .setCancelable(false)
            .setPositiveButton(R.string.win_again) { _, _ -> startNewGame() }
            .setNegativeButton(R.string.win_menu) { _, _ -> finish() }
            .show()
    }

    private fun confirmRestart() {
        activeDialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.restart_title)
            .setMessage(R.string.restart_message)
            .setPositiveButton(R.string.restart_yes) { _, _ -> startNewGame() }
            .setNegativeButton(R.string.restart_cancel, null)
            .show()
    }

    companion object {
        const val EXTRA_PLAYERS = "players"
        private const val DICE_TICKS = 9
        private const val DICE_TICK_MS = 70L
    }
}
