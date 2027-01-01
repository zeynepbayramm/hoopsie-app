package com.hoopsie.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Thin line icons drawn for Hoopsie, on a 24 x 24 grid. */
object HoopsieIcons {
    val Home by lazy { icon("home", "M4 11L12 4L20 11V20H14V14H10V20H4Z") }
    val Journey by lazy { icon("journey", "M6 20C12 20 18 18 18 14C18 10 6 13 6 8C6 5 10 4 15 4M15 4L12.500 1.800M15 4L12.500 6.200") }
    val Patterns by lazy { icon("patterns", "M4 4H11V13H4ZM13 4H20V9H13ZM13 11H20V20H13ZM4 15H11V20H4Z") }
    val Journal by lazy { icon("journal", "M6 3H19V21H6ZM4 7H8M4 12H8M4 17H8M11 9L16 14M16 9L11 14") }
    val Heart by lazy { icon("heart", HEART) }
    val HeartFilled by lazy { icon("heartFilled", HEART, filled = true) }
    val Lock by lazy { icon("lock", "M5 11H19V20H5ZM8 11V8A4 4 0 0 1 16 8V11") }
    val Trash by lazy { icon("trash", "M5 7H19M10 7V4.500H14V7M7 7L8 20H16L17 7M10.500 11V16M13.500 11V16") }
    val Plus by lazy { icon("plus", "M12 5V19M5 12H19") }
    val Back by lazy { icon("back", "M15 5L8 12L15 19") }
    val Undo by lazy { icon("undo", "M8 5L4 9L8 13M4 9H14A5 5 0 0 1 14 19H9") }
    val Needle by lazy { icon("needle", "M4 20L16 8M16 8A2.500 2.500 0 1 1 19.500 4.500A2.500 2.500 0 1 1 16 8") }
    val Mirror by lazy { icon("mirror", "M12 3V21M9 7L4 17H9ZM15 7L20 17H15Z") }
    val Unpick by lazy { icon("unpick", "M5 5L19 19M19 5L14.500 9.500M9.500 14.500L5 19") }
    val Cloth by lazy { icon("cloth", "M4 4H20V20H4ZM4 9.300H20M4 14.600H20M9.300 4V20M14.600 4V20") }
    val Fit by lazy { icon("fit", "M4 9V4H9M15 4H20V9M20 15V20H15M9 20H4V15") }
    val Chart by lazy { icon("chart", "M6 3H14L19 8V21H6ZM14 3V8H19M9.500 12L15.500 18M15.500 12L9.500 18") }
    val Check by lazy { icon("check", "M5 12.500L10 17.500L19 7") }

    private const val HEART = "M12 20C5 15 3 11.500 3 8.500A4.500 4.500 0 0 1 12 6.500A4.500 4.500 0 0 1 21 8.500C21 11.500 19 15 12 20Z"

    private fun icon(name: String, path: String, filled: Boolean = false): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
            pathData = addPathNodes(path),
            fill = if (filled) SolidColor(Color.Black) else null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ).build()
}
