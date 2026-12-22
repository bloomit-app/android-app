package com.bloomit.android.ui.theme

import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Corner shapes and the curved bottoms of headers and of the tree scene */

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

// The curve is lower on the left than on the right
val CurvedBottomShape = GenericShape { size, _ ->
    moveTo(0f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height * 0.80f)
    cubicTo(
        size.width * 0.70f, size.height * 1.00f,
        size.width * 0.35f, size.height * 0.94f,
        0f, size.height,
    )
    close()
}

// Convex bottom: the hill goes over the page background
val HillBottomShape = GenericShape { size, _ ->
    moveTo(0f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height * 0.86f)
    cubicTo(
        size.width * 0.80f, size.height * 1.02f,
        size.width * 0.20f, size.height * 1.02f,
        0f, size.height * 0.86f,
    )
    close()
}
