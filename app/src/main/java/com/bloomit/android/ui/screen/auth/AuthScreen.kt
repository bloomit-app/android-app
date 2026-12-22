package com.bloomit.android.ui.screen.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bloomit.android.R
import com.bloomit.android.ui.components.CollapsingHeaderLayout
import com.bloomit.android.ui.components.PrimaryButton
import com.bloomit.android.ui.components.ScreenHeader
import com.bloomit.android.ui.components.SectionCard
import com.bloomit.android.ui.components.SegmentedToggle
import com.bloomit.android.ui.components.collapsedScreenHeaderHeight
import com.bloomit.android.ui.theme.AppTheme
import kotlinx.coroutines.launch

/** Sign in or account creation, with Google or with an email and a password */

// skipLabel shows a "continue without account" link, used during the first setup
@Composable
fun AuthScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    skipLabel: String? = null,
    viewModel: AuthViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = AppTheme.colors
    val dimens = AppTheme.dimens
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.done) {
        if (state.done) {
            viewModel.onClosed()
            onClose()
        }
    }
    BackHandler(onBack = onClose)

    CollapsingHeaderLayout(
        collapsedHeight = collapsedScreenHeaderHeight(hasBack = true),
        modifier = modifier.imePadding(),
        header = { fraction, heightModifier ->
            ScreenHeader(
                title = stringResource(R.string.auth_title),
                subtitle = stringResource(R.string.auth_subtitle),
                icon = R.drawable.ic_cloud,
                onBack = onClose,
                collapseFraction = fraction,
                modifier = heightModifier,
            )
        },
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = dimens.screenPadding)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(dimens.spaceM),
        ) {
            SectionCard {
                Text(
                    text = stringResource(R.string.auth_benefits),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }

            OutlinedButton(
                onClick = {
                    scope.launch {
                        when (val result = requestGoogleIdToken(context)) {
                            is GoogleResult.Token -> viewModel.signInWithGoogle(result.idToken)
                            GoogleResult.Canceled -> Unit
                            GoogleResult.NoAccount -> viewModel.showError(R.string.auth_error_no_google_account)
                            GoogleResult.NotConfigured -> viewModel.showError(R.string.auth_error_google_not_configured)
                            GoogleResult.Failed -> viewModel.showError(R.string.auth_error_google)
                        }
                    }
                },
                enabled = !state.loading,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = colors.primaryDark)
                Text(
                    text = stringResource(R.string.auth_google),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textTitle,
                    modifier = Modifier.padding(start = dimens.spaceS),
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dimens.spaceS)) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = colors.divider)
                Text(stringResource(R.string.auth_or), style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                HorizontalDivider(modifier = Modifier.weight(1f), color = colors.divider)
            }

            SegmentedToggle(
                options = listOf(stringResource(R.string.auth_mode_register), stringResource(R.string.auth_mode_login)),
                selectedIndex = if (state.mode == AuthMode.REGISTER) 0 else 1,
                onSelect = { viewModel.setMode(if (it == 0) AuthMode.REGISTER else AuthMode.LOGIN) },
                accent = colors.primary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.primary,
                focusedLabelColor = colors.primary,
                unfocusedBorderColor = colors.track,
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                cursorColor = colors.primary,
            )
            if (state.mode == AuthMode.REGISTER) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = viewModel::onNameChange,
                    label = { Text(stringResource(R.string.auth_name)) },
                    singleLine = true,
                    shape = RoundedCornerShape(dimens.cardCorner),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                label = { Text(stringResource(R.string.auth_email)) },
                singleLine = true,
                shape = RoundedCornerShape(dimens.cardCorner),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                label = { Text(stringResource(R.string.auth_password)) },
                supportingText = if (state.mode == AuthMode.REGISTER) {
                    { Text(stringResource(R.string.auth_password_hint)) }
                } else {
                    null
                },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                shape = RoundedCornerShape(dimens.cardCorner),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )

            state.error?.let { error ->
                Text(
                    text = stringResource(error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.steps,
                )
            }

            if (state.loading) {
                CircularProgressIndicator(
                    color = colors.primary,
                    modifier = Modifier
                        .size(36.dp)
                        .align(Alignment.CenterHorizontally),
                )
            } else {
                PrimaryButton(
                    text = stringResource(if (state.mode == AuthMode.REGISTER) R.string.auth_submit_register else R.string.auth_submit_login),
                    onClick = viewModel::submit,
                    icon = null,
                )
            }

            if (state.mode == AuthMode.REGISTER) {
                Text(
                    text = stringResource(R.string.auth_terms),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (skipLabel != null) {
                TextButton(onClick = onClose, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(skipLabel, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                }
            }
        }
    }
}
