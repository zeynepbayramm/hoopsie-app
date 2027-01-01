package com.hoopsie.app.domain.model

/** The twelve threads in the box. [code] is the letter used in the pattern files and in saved projects. */
enum class ThreadColor(val code: Char, val argb: Long) {
    Burgundy('r', 0xFF9B1230),
    Rose('p', 0xFFD4687F),
    Blush('b', 0xFFEFB0BC),
    Cinnamon('c', 0xFFA9705C),
    Cream('w', 0xFFFDF5EC),
    Sage('g', 0xFF8A9660),
    Olive('d', 0xFF56613A),
    Honey('y', 0xFFE0B45F),
    Plum('k', 0xFF54212B),
    Lilac('l', 0xFFB094C2),
    Apricot('o', 0xFFE58F33),
    Sky('m', 0xFF7D9BC1);

    /** Rough brightness, 0..765. Used to pick a clearly different colour in an oops hunt. */
    val brightness: Int
        get() = ((argb shr 16) and 0xFF).toInt() + ((argb shr 8) and 0xFF).toInt() + (argb and 0xFF).toInt()

    companion object {
        private val byCode = entries.associateBy { it.code }
        fun fromCode(code: Char): ThreadColor? = byCode[code]
    }
}
