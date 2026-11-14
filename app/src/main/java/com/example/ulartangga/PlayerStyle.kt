package com.example.ulartangga

import android.app.Activity
import android.graphics.Color
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/** Warna pion tiap pemain (maksimal 4). */
object PlayerStyle {
    val COLORS: IntArray = intArrayOf(
        Color.parseColor("#E53935"), // merah
        Color.parseColor("#1E88E5"), // biru
        Color.parseColor("#43A047"), // hijau
        Color.parseColor("#FB8C00"), // oranye
    )
}

/**
 * Membuat layar tampil edge-to-edge (wajib di Android 15) dan memberi padding
 * pada [root] sebesar status bar, navigation bar, dan cutout agar konten tidak tertutup.
 */
fun Activity.setupEdgeToEdge(root: View) {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    WindowInsetsControllerCompat(window, window.decorView).apply {
        isAppearanceLightStatusBars = true
        isAppearanceLightNavigationBars = true
    }

    val left = root.paddingLeft
    val top = root.paddingTop
    val right = root.paddingRight
    val bottom = root.paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        view.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom + bars.bottom)
        insets
    }
}
