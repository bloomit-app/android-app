package com.bloomit.android.ui.screen.profilesetup.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bloomit.android.R
import com.bloomit.android.ui.screen.profile.answerLabel
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme

/** Expandable card of one profile question with its answers */

@Composable
fun ProfileQuestionCard(
    title: String,
    subtitle: String,
    @DrawableRes icon: Int,
    expanded: Boolean,
    options: List<String>,
    selectedOption: String?,
    onHeaderClick: () -> Unit,
    onOptionClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val dimens = AppTheme.dimens

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(dimens.cardCorner),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onHeaderClick)
                    .padding(dimens.spaceM),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        tint = colors.primaryDark,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(Modifier.width(dimens.spaceM))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textTitle,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selectedOption != null) colors.primary else colors.textSecondary,
                    )
                }
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.rotate(if (expanded) 180f else 0f),
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = dimens.spaceM)
                        .padding(bottom = dimens.spaceS),
                    verticalArrangement = Arrangement.spacedBy(dimens.spaceXs),
                ) {
                    options.forEach { option ->
                        val selected = option == selectedOption
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(dimens.spaceS))
                                .clickable { onOptionClick(option) }
                                .padding(horizontal = dimens.spaceS, vertical = dimens.spaceM),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = answerLabel(option),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selected) colors.primary else colors.textPrimary,
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = colors.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private val PreviewOptions = listOf("lose_weight", "stay_active", "endurance", "less_stress")

@Preview(name = "Closed", showBackground = true, backgroundColor = 0xFFF7F8FA)
@Composable
private fun ProfileQuestionCardCollapsedPreview() {
    BloomItTheme {
        ProfileQuestionCard(
            title = "What kind of walker are you?",
            subtitle = "Pick your profile",
            icon = R.drawable.ic_footprints,
            expanded = false,
            options = emptyList(),
            selectedOption = null,
            onHeaderClick = {},
            onOptionClick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Open", showBackground = true, backgroundColor = 0xFFF7F8FA)
@Composable
private fun ProfileQuestionCardExpandedPreview() {
    BloomItTheme {
        ProfileQuestionCard(
            title = "What is your main goal?",
            subtitle = "Stay active",
            icon = R.drawable.ic_target,
            expanded = true,
            options = PreviewOptions,
            selectedOption = "stay_active",
            onHeaderClick = {},
            onOptionClick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
