package com.petalo.ciclo.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path

/** Corazón centrado en [c] con ancho aproximado [size]. */
fun heartPath(c: Offset, size: Float): Path = Path().apply {
    val w = size
    val h = size * 0.9f
    val x = c.x - w / 2
    val y = c.y - h / 2
    moveTo(x + w / 2, y + h)
    cubicTo(x - w * 0.1f, y + h * 0.55f, x + w * 0.05f, y - h * 0.15f, x + w / 2, y + h * 0.25f)
    cubicTo(x + w * 0.95f, y - h * 0.15f, x + w * 1.1f, y + h * 0.55f, x + w / 2, y + h)
    close()
}

/** Destello de cuatro puntas. */
fun sparklePath(c: Offset, size: Float): Path = Path().apply {
    val r = size / 2
    val k = r * 0.22f
    moveTo(c.x, c.y - r)
    quadraticTo(c.x + k, c.y - k, c.x + r, c.y)
    quadraticTo(c.x + k, c.y + k, c.x, c.y + r)
    quadraticTo(c.x - k, c.y + k, c.x - r, c.y)
    quadraticTo(c.x - k, c.y - k, c.x, c.y - r)
    close()
}
