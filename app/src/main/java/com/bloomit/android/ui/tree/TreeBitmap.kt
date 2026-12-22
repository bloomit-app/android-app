package com.bloomit.android.ui.tree

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.bloomit.android.data.model.DayPeriod
import com.bloomit.android.data.model.TreeDecor
import com.bloomit.android.data.model.TreeHealth
import com.bloomit.android.data.model.TreeSpecies
import com.bloomit.android.data.model.TreeStage

/** Draws the tree scene into a bitmap, outside of Compose, for home screen widgets */

fun renderTreeScene(
    widthPx: Int,
    heightPx: Int,
    density: Float,
    stage: TreeStage,
    health: TreeHealth,
    species: TreeSpecies,
    decor: TreeDecor,
    period: DayPeriod,
): Bitmap {
    val image = ImageBitmap(widthPx, heightPx)
    val size = Size(widthPx.toFloat(), heightPx.toFloat())
    CanvasDrawScope().draw(Density(density), LayoutDirection.Ltr, Canvas(image), size) {
        drawScenery(decor, period)
        val treeHeight = size.height * 0.6f
        val area = Size(size.width, treeHeight)
        val origin = Offset(0f, size.height * 0.95f - treeHeight)
        drawTree(prepareTree(stage, health), treePalette(species, health), swayDegrees = 0f, area = area, origin = origin)
    }
    return image.asAndroidBitmap()
}
