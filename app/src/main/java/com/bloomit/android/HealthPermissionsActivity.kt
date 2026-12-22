package com.bloomit.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.bloomit.android.ui.components.PrimaryButton
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme

/** Page opened by Health Connect to explain which health data Bloomit reads and why */

class HealthPermissionsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BloomItTheme {
                val colors = AppTheme.colors
                val dimens = AppTheme.dimens
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background)
                        .systemBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(dimens.screenPadding),
                    verticalArrangement = Arrangement.spacedBy(dimens.spaceM),
                ) {
                    Text(
                        text = stringResource(R.string.health_rationale_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textTitle,
                    )
                    Text(
                        text = stringResource(R.string.health_rationale_text),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary,
                    )
                    PrimaryButton(text = stringResource(R.string.action_close), onClick = { finish() }, icon = null)
                }
            }
        }
    }
}
