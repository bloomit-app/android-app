package com.bloomit.android.ui.screen.profile

import android.content.Intent
import android.net.Uri
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bloomit.android.BuildConfig
import com.bloomit.android.R
import com.bloomit.android.data.billing.BillingManager
import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.PremiumPlan
import com.bloomit.android.data.model.ProfileQuestionType
import com.bloomit.android.data.repository.PreviewData
import com.bloomit.android.data.sync.SyncStatus
import com.bloomit.android.ui.components.CollapsingHeaderLayout
import com.bloomit.android.ui.components.PillButton
import com.bloomit.android.ui.components.ScreenHeader
import com.bloomit.android.ui.components.SectionCard
import com.bloomit.android.ui.components.SettingsRow
import com.bloomit.android.ui.components.collapsedScreenHeaderHeight
import com.bloomit.android.ui.screen.wellness.DuoHandlers
import com.bloomit.android.ui.screen.wellness.DuoSheet
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme
import com.bloomit.android.ui.tree.labelRes

/** Profile tab: identity and key numbers, answers, habits, account, cloud sync and subscription */

class AccountHandlers(
    val onSignIn: () -> Unit,
    val onSignOut: () -> Unit,
    val onDeleteAccount: () -> Unit,
    val onSyncNow: () -> Unit,
    // Asks the Health Connect permissions, then turns the import on
    val onEnableHealthConnect: () -> Unit,
    val onDisableHealthConnect: () -> Unit,
) {
    companion object {
        val None = AccountHandlers({}, {}, {}, {}, {}, {})
    }
}

@Composable
fun ProfileScreen(
    state: AppState,
    syncStatus: SyncStatus,
    busy: Boolean,
    account: AccountHandlers,
    duo: DuoHandlers,
    healthConnectAvailable: Boolean,
    onEditProfile: () -> Unit,
    onManageHabits: () -> Unit,
    onOpenPremium: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val dimens = AppTheme.dimens
    val context = LocalContext.current
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var showDuo by rememberSaveable { mutableStateOf(false) }

    CollapsingHeaderLayout(
        collapsedHeight = collapsedScreenHeaderHeight(hasBack = false),
        modifier = modifier,
        header = { fraction, heightModifier ->
            ScreenHeader(
                title = stringResource(R.string.profile_title),
                subtitle = stringResource(if (state.isPremium) R.string.profile_plan_premium else R.string.profile_plan_free),
                icon = R.drawable.ic_nav_profile,
                collapseFraction = fraction,
                modifier = heightModifier,
            )
        },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = dimens.screenPadding),
            verticalArrangement = Arrangement.spacedBy(dimens.spaceM),
        ) {
            IdentityCard(state = state, onEditProfile = onEditProfile)

            SectionCard {
                Text(
                    text = stringResource(R.string.profile_answers_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textTitle,
                )
                Spacer(Modifier.height(dimens.spaceS))
                ProfileQuestionType.entries.forEach { type ->
                    SettingsRow(
                        icon = type.icon(),
                        title = state.profileAnswers[type]?.let { answerLabel(it) } ?: stringResource(R.string.profile_not_set),
                        subtitle = stringResource(type.shortTitleRes()),
                        onClick = onEditProfile,
                    )
                }
            }

            SectionCard {
                SettingsRow(
                    icon = R.drawable.ic_seedling,
                    title = stringResource(R.string.profile_habits),
                    subtitle = pluralStringResource(R.plurals.profile_habits_count, state.visibleHabits.size, state.visibleHabits.size),
                    onClick = onManageHabits,
                )
                SettingsRow(
                    icon = R.drawable.ic_duo,
                    title = stringResource(R.string.duo_title),
                    subtitle = state.duoPartner?.let { stringResource(R.string.duo_with, it.name) }
                        ?: stringResource(R.string.profile_duo_none),
                    onClick = { showDuo = true },
                )
                SettingsRow(
                    icon = R.drawable.ic_nav_premium,
                    title = stringResource(R.string.profile_subscription),
                    subtitle = stringResource(
                        when (state.premiumPlan.takeIf { state.isPremium }) {
                            PremiumPlan.YEARLY -> R.string.profile_subscription_yearly
                            PremiumPlan.MONTHLY -> R.string.profile_subscription_monthly
                            null -> if (state.isPremium) R.string.profile_subscription_active else R.string.profile_subscription_free
                        },
                    ),
                    tint = colors.premiumText,
                    container = colors.premiumContainer,
                    onClick = {
                        if (state.isPremium) {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BillingManager.MANAGE_URL)))
                        } else {
                            onOpenPremium()
                        }
                    },
                )
            }

            AccountCard(
                state = state,
                syncStatus = syncStatus,
                busy = busy,
                account = account,
                healthConnectAvailable = healthConnectAvailable,
                onAskSignOut = { confirmSignOut = true },
                onAskDelete = { confirmDelete = true },
                onOpenPremium = onOpenPremium,
            )

            Text(
                text = stringResource(R.string.profile_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(dimens.spaceL))
        }
    }

    if (showDuo) DuoSheet(state = state, handlers = duo, busy = busy, onDismiss = { showDuo = false })

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text(stringResource(R.string.account_sign_out_title)) },
            text = { Text(stringResource(R.string.account_sign_out_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmSignOut = false
                    account.onSignOut()
                }) { Text(stringResource(R.string.account_sign_out)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) { Text(stringResource(R.string.action_cancel)) }
            },
            containerColor = colors.surface,
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.account_delete_title)) },
            text = {
                Text(
                    stringResource(
                        if (state.isPremium) R.string.account_delete_text_premium else R.string.account_delete_text,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    account.onDeleteAccount()
                }) { Text(stringResource(R.string.account_delete_confirm), color = colors.steps) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) }
            },
            containerColor = colors.surface,
        )
    }
}

@Composable
private fun IdentityCard(state: AppState, onEditProfile: () -> Unit) {
    val colors = AppTheme.colors
    val dimens = AppTheme.dimens
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dimens.spaceM)) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(colors.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = state.userName.take(1).uppercase(),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimary,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = state.userName, style = MaterialTheme.typography.headlineSmall, color = colors.textTitle)
                Text(
                    text = stringResource(if (state.isPremium) R.string.profile_member_premium else R.string.profile_member_free),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.isPremium) colors.premiumText else colors.textSecondary,
                )
            }
            PillButton(text = stringResource(R.string.action_edit), onClick = onEditProfile, color = colors.primary, icon = null)
        }
        Spacer(Modifier.height(dimens.spaceM))
        HorizontalDivider(color = colors.divider)
        Spacer(Modifier.height(dimens.spaceM))
        Row(modifier = Modifier.fillMaxWidth()) {
            KeyFigure(
                value = state.currentStreak.toString(),
                label = pluralStringResource(R.plurals.profile_streak_label, state.currentStreak),
                modifier = Modifier.weight(1f),
            )
            KeyFigure(
                value = state.recordStreak.toString(),
                label = stringResource(R.string.profile_record_label),
                modifier = Modifier.weight(1f),
            )
            KeyFigure(
                value = stringResource(state.treeStage.labelRes()),
                label = stringResource(R.string.profile_tree_label),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun AccountCard(
    state: AppState,
    syncStatus: SyncStatus,
    busy: Boolean,
    account: AccountHandlers,
    healthConnectAvailable: Boolean,
    onAskSignOut: () -> Unit,
    onAskDelete: () -> Unit,
    onOpenPremium: () -> Unit,
) {
    val colors = AppTheme.colors
    val dimens = AppTheme.dimens
    SectionCard {
        Text(
            text = stringResource(R.string.account_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.textTitle,
        )
        Spacer(Modifier.height(dimens.spaceS))

        val signedIn = state.account
        if (signedIn == null) {
            SettingsRow(
                icon = R.drawable.ic_cloud,
                title = stringResource(R.string.account_sign_in),
                subtitle = stringResource(R.string.account_sign_in_hint),
                tint = colors.hydration,
                container = colors.hydrationContainer,
                onClick = account.onSignIn,
            )
            SettingsRow(
                icon = R.drawable.ic_lock,
                title = stringResource(R.string.profile_data),
                subtitle = stringResource(R.string.profile_data_local),
            )
        } else {
            SettingsRow(
                icon = R.drawable.ic_nav_profile,
                title = signedIn.email ?: stringResource(R.string.account_google),
                subtitle = stringResource(R.string.account_signed_in),
            )
            SettingsRow(
                icon = R.drawable.ic_cloud,
                title = stringResource(R.string.profile_data),
                subtitle = syncText(state, syncStatus),
                tint = colors.hydration,
                container = colors.hydrationContainer,
                onClick = if (state.syncEnabled) account.onSyncNow else onOpenPremium,
            )
        }

        if (state.isPremium && healthConnectAvailable) {
            SettingsRow(
                icon = R.drawable.ic_heart,
                title = stringResource(R.string.health_connect_title),
                subtitle = stringResource(R.string.health_connect_text),
                tint = colors.steps,
                container = colors.stepsContainer,
                trailing = {
                    Switch(
                        checked = state.healthConnectEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) account.onEnableHealthConnect() else account.onDisableHealthConnect()
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = colors.primary),
                    )
                },
            )
        }

        if (signedIn != null) {
            Spacer(Modifier.height(dimens.spaceS))
            Row(horizontalArrangement = Arrangement.spacedBy(dimens.spaceS)) {
                PillButton(
                    text = stringResource(R.string.account_sign_out),
                    onClick = onAskSignOut,
                    color = colors.textSecondary,
                    icon = null,
                    modifier = Modifier.weight(1f),
                )
                PillButton(
                    text = stringResource(R.string.account_delete),
                    onClick = { if (!busy) onAskDelete() },
                    color = colors.steps,
                    icon = null,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun syncText(state: AppState, status: SyncStatus): String = when {
    !state.syncEnabled -> stringResource(R.string.profile_data_account_free)
    status is SyncStatus.Running -> stringResource(R.string.sync_running)
    status is SyncStatus.Failed && status.offline -> stringResource(R.string.sync_offline)
    status is SyncStatus.Failed -> stringResource(R.string.sync_failed)
    state.lastSyncAt != null -> stringResource(
        R.string.sync_done,
        DateUtils.getRelativeTimeSpanString(state.lastSyncAt).toString(),
    )
    else -> stringResource(R.string.profile_data_cloud)
}

@Composable
private fun KeyFigure(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = AppTheme.colors.textTitle,
            maxLines = 1,
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = AppTheme.colors.textSecondary, maxLines = 1)
    }
}

@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun ProfileScreenPreview() {
    BloomItTheme {
        ProfileScreen(
            state = PreviewData.previewState,
            syncStatus = SyncStatus.Idle,
            busy = false,
            account = AccountHandlers.None,
            duo = DuoHandlers.None,
            healthConnectAvailable = false,
            onEditProfile = {},
            onManageHabits = {},
            onOpenPremium = {},
        )
    }
}
