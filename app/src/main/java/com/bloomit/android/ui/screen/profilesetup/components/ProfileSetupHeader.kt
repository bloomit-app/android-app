package com.bloomit.android.ui.screen.profilesetup.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bloomit.android.R
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme
import com.bloomit.android.ui.theme.CurvedBottomShape
import com.bloomit.android.ui.theme.HillLight

/** Welcome header of the first setup with the walker illustration */

@Composable
fun ProfileSetupHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val dimens = AppTheme.dimens

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(dimens.setupHeaderHeight)
            .background(colors.skyBottom),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(CurvedBottomShape)
                .background(colors.primary),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.64f)
                    .statusBarsPadding()
                    .padding(horizontal = dimens.screenPadding, vertical = dimens.spaceM),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.onPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onPrimary,
                )
            }
        }

        Canvas(modifier = Modifier.matchParentSize()) { drawHills() }

                Image(
            painter = painterResource(R.drawable.walker_umbrella),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = dimens.spaceXl, bottom = dimens.spaceM)
                .height(200.dp),
        )
    }
}

private fun DrawScope.drawHills() {
    val w = size.width
    val h = size.height

    drawOval(
        color = HillLight.copy(alpha = 0.6f),
        topLeft = Offset(-w * 0.2f, h * 0.80f),
        size = Size(w * 0.7f, h * 0.4f),
    )
    drawOval(
        color = HillLight,
        topLeft = Offset(w * 0.1f, h * 0.84f),
        size = Size(w * 0.9f, h * 0.4f),
    )
}

@Preview(showBackground = true)
@Composable
private fun ProfileSetupHeaderPreview() {
    BloomItTheme {
        ProfileSetupHeader(
            title = "Bienvenue",
            subtitle = "Fais grandir ton arbre en prenant soin de toi.",
        )
    }
}
