package com.hoopsie.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** A fabric. With a [check] colour it is gingham. The order matters: patterns and rewards refer to the index. */
data class Cloth(val base: Color, val check: Color? = null) {
    val isDark: Boolean get() = base.luminance() < 0.2f

    companion object {
        val all = listOf(
            Cloth(Color(0xFFDCC8D4)),
            Cloth(Color(0xFFC5D0DC)),
            Cloth(Color(0xFFF3DCD9)),
            Cloth(Color(0xFFCFD4BD)),
            Cloth(Color(0xFF5A2130)),
            Cloth(Color(0xFFF6E7B9)),
            Cloth(Color(0xFFF6DFE0), Color(0xFFE9A9B4)),
            Cloth(Color(0xFF2F3A57)),
            Cloth(Color(0xFFC9DFD3)),
            Cloth(Color(0xFFEEF1F4), Color(0xFFA9BDD6)),
            Cloth(Color(0xFF2B2329)),
            Cloth(Color(0xFFB9D9DA)),
            Cloth(Color(0xFFECC79D)),
            Cloth(Color(0xFF1F4A45)),
            Cloth(Color(0xFFF4C9B4), Color(0xFFD98A78)),
            Cloth(Color(0xFFF3EAD9), Color(0xFFB9C79B)),
            Cloth(Color(0xFF46305C)),
            Cloth(Color(0xFFFFF6F1), Color(0xFFEFB0BC)),
        )

        operator fun get(index: Int): Cloth = all[index.coerceIn(all.indices)]
    }
}
