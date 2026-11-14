package com.example.ulartangga

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        setupEdgeToEdge(findViewById(R.id.root))

        mapOf(R.id.btn2 to 2, R.id.btn3 to 3, R.id.btn4 to 4).forEach { (id, players) ->
            findViewById<View>(id).setOnClickListener { startGame(players) }
        }
        findViewById<View>(R.id.btnPunishments).setOnClickListener {
            startActivity(Intent(this, PunishmentEditorActivity::class.java))
        }
    }

    private fun startGame(players: Int) {
        val intent = Intent(this, GameActivity::class.java)
            .putExtra(GameActivity.EXTRA_PLAYERS, players)
        startActivity(intent)
    }
}
