package com.bloomit.android.ui.screen.wellness

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bloomit.android.R
import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.DuoPartner
import com.bloomit.android.data.model.TreeDecor
import com.bloomit.android.data.model.TreeHealth
import com.bloomit.android.data.model.TreeSpecies
import com.bloomit.android.data.model.TreeStage
import com.bloomit.android.data.repository.BloomItActions
import com.bloomit.android.ui.components.PillButton
import com.bloomit.android.ui.components.PrimaryButton
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.tree.SceneryPreview
import com.bloomit.android.ui.tree.TreeArt
import com.bloomit.android.ui.tree.labelRes
import com.bloomit.android.ui.tree.rememberDayPeriod
import java.text.DateFormat
import java.util.Date

/** Bottom sheets of the Premium space: shared tree (invite, join, leave) and garden (species and decor) */

class DuoHandlers(
    val onCreateInvite: () -> Unit,
    val onCancelInvite: () -> Unit,
    val onJoin: (String) -> Unit,
    val onLeave: () -> Unit,
    val onSignIn: () -> Unit,
) {
    companion object {
        val None = DuoHandlers({}, {}, {}, {}, {})
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuoSheet(state: AppState, handlers: DuoHandlers, busy: Boolean, onDismiss: () -> Unit) {
    val colors = AppTheme.colors
    val partner = state.duoPartner

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = AppTheme.dimens.screenPadding)
                .padding(bottom = AppTheme.dimens.spaceL),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppTheme.dimens.spaceM),
        ) {
            Text(
                text = stringResource(R.string.duo_title),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textTitle,
            )
            when {
                !state.isSignedIn -> {
                    Text(
                        text = stringResource(R.string.duo_sign_in_needed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    PrimaryButton(
                        text = stringResource(R.string.account_sign_in),
                        onClick = {
                            onDismiss()
                            handlers.onSignIn()
                        },
                        icon = null,
                    )
                }
                partner != null -> ActiveDuo(state, partner, handlers, busy, onDismiss)
                else -> NoDuo(state, handlers, busy)
            }
        }
    }
}

@Composable
private fun ActiveDuo(state: AppState, partner: DuoPartner, handlers: DuoHandlers, busy: Boolean, onDismiss: () -> Unit) {
    val colors = AppTheme.colors
    Text(
        text = stringResource(R.string.duo_active_text, partner.name),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textSecondary,
        textAlign = TextAlign.Center,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.dimens.spaceL), verticalAlignment = Alignment.Bottom) {
        DuoTree(stringResource(R.string.home_streak_you), state.currentStreak, state.treeStage, state.treeHealth, state.effectiveSpecies)
        DuoTree(partner.name, partner.streakDays, partner.stage, partner.health, state.effectiveSpecies)
    }
    Surface(shape = RoundedCornerShape(14.dp), color = colors.primaryContainer) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TreeArt(
                stage = partner.sharedStage,
                health = TreeHealth.HEALTHY,
                species = state.effectiveSpecies,
                animated = false,
                modifier = Modifier.height(48.dp),
            )
            Column {
                Text(
                    text = stringResource(R.string.duo_shared_tree),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.primaryDeep,
                )
                Text(
                    text = stringResource(R.string.duo_shared_streak, partner.sharedStreak),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
    }
    TextButton(
        onClick = {
            handlers.onLeave()
            onDismiss()
        },
        enabled = !busy,
    ) {
        Text(text = stringResource(R.string.duo_leave), color = colors.steps)
    }
}

@Composable
private fun DuoTree(name: String, streak: Int, stage: TreeStage, health: TreeHealth, species: TreeSpecies) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        TreeArt(stage = stage, health = health, species = species, animated = false, modifier = Modifier.height(72.dp))
        Text(text = name, style = MaterialTheme.typography.labelLarge, color = AppTheme.colors.textTitle, maxLines = 1)
        Text(
            text = stringResource(R.string.duo_streak_days, streak),
            style = MaterialTheme.typography.labelSmall,
            color = AppTheme.colors.textSecondary,
        )
    }
}

@Composable
private fun NoDuo(state: AppState, handlers: DuoHandlers, busy: Boolean) {
    val colors = AppTheme.colors
    val context = LocalContext.current
    var code by rememberSaveable { mutableStateOf("") }
    val invite = state.duoInvite?.takeIf { it.expiresAtMillis > System.currentTimeMillis() }

    Text(
        text = stringResource(R.string.duo_explain),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textSecondary,
        textAlign = TextAlign.Center,
    )

    Text(
        text = stringResource(R.string.duo_invite_title),
        style = MaterialTheme.typography.titleMedium,
        color = colors.textTitle,
        modifier = Modifier.fillMaxWidth(),
    )
    when {
        invite != null -> {
            val shareText = stringResource(R.string.duo_share_text, invite.code)
            Text(
                text = invite.code,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp,
                letterSpacing = 6.sp,
                color = colors.primaryDeep,
            )
            Text(
                text = stringResource(
                    R.string.duo_code_valid_until,
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(invite.expiresAtMillis)),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.dimens.spaceS)) {
                PillButton(
                    text = stringResource(R.string.duo_share),
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText)
                        context.startActivity(Intent.createChooser(send, null))
                    },
                    color = colors.primary,
                    icon = null,
                    filled = true,
                )
                PillButton(text = stringResource(R.string.duo_cancel_code), onClick = handlers.onCancelInvite, color = colors.textSecondary, icon = null)
            }
        }
        state.isPremium -> PrimaryButton(
            text = stringResource(R.string.duo_create_code),
            onClick = handlers.onCreateInvite,
            enabled = !busy,
            icon = null,
        )
        else -> Text(
            text = stringResource(R.string.duo_premium_to_invite),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    HorizontalDivider(color = colors.divider)

    Text(
        text = stringResource(R.string.duo_join_title),
        style = MaterialTheme.typography.titleMedium,
        color = colors.textTitle,
        modifier = Modifier.fillMaxWidth(),
    )
    val canJoin = code.length == CODE_LENGTH && !busy
    OutlinedTextField(
        value = code,
        onValueChange = { value -> code = value.uppercase().filter { it.isLetterOrDigit() }.take(CODE_LENGTH) },
        label = { Text(stringResource(R.string.duo_code_label)) },
        singleLine = true,
        shape = RoundedCornerShape(AppTheme.dimens.cardCorner),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { if (canJoin) handlers.onJoin(code) }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.primary,
            focusedLabelColor = colors.primary,
            cursorColor = colors.primary,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
    PrimaryButton(
        text = stringResource(R.string.duo_join),
        onClick = { handlers.onJoin(code) },
        enabled = canJoin,
        icon = null,
    )
}

private const val CODE_LENGTH = 6

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GardenSheet(state: AppState, actions: BloomItActions, onDismiss: () -> Unit) {
    val colors = AppTheme.colors
    val dimens = AppTheme.dimens
    val period = rememberDayPeriod()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = dimens.screenPadding)
                .padding(bottom = dimens.spaceL),
            verticalArrangement = Arrangement.spacedBy(dimens.spaceM),
        ) {
            Text(
                text = stringResource(R.string.garden_title),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textTitle,
            )
            Text(
                text = stringResource(R.string.garden_species),
                style = MaterialTheme.typography.titleSmall,
                color = colors.textSecondary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(dimens.spaceS)) {
                TreeSpecies.entries.forEach { species ->
                    ChoiceCard(
                        label = stringResource(species.labelRes()),
                        selected = state.species == species,
                        onClick = { actions.setSpecies(species) },
                        modifier = Modifier.weight(1f),
                    ) {
                        TreeArt(
                            stage = TreeStage.BLOOMING,
                            health = TreeHealth.HEALTHY,
                            species = species,
                            animated = false,
                            modifier = Modifier.height(64.dp),
                        )
                    }
                }
            }
            Text(
                text = stringResource(R.string.garden_decor),
                style = MaterialTheme.typography.titleSmall,
                color = colors.textSecondary,
            )
            Text(
                text = stringResource(R.string.garden_decor_hint),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
            )
            TreeDecor.entries.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(dimens.spaceS)) {
                    row.forEach { decor ->
                        ChoiceCard(
                            label = stringResource(decor.labelRes()),
                            selected = state.decor == decor,
                            onClick = { actions.setDecor(decor) },
                            modifier = Modifier.weight(1f),
                        ) {
                            SceneryPreview(
                                decor = decor,
                                period = period,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(64.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                        }
                    }
                    // Keeps the cards of the last row at the same width
                    repeat(3 - row.size) { Box(modifier = Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun ChoiceCard(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit,
) {
    val colors = AppTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.primaryContainer else colors.background,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.divider),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            preview()
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) colors.primaryDeep else colors.textSecondary,
                maxLines = 1,
            )
        }
    }
}
