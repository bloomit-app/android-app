package com.bloomit.android.ui.screen.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bloomit.android.R
import com.bloomit.android.data.AppContainer
import com.bloomit.android.data.model.ProfileQuestionType
import com.bloomit.android.data.model.ProfileQuestions
import com.bloomit.android.data.repository.BloomItRepository
import com.bloomit.android.ui.components.PrimaryButton
import com.bloomit.android.ui.components.CollapsingHeaderLayout
import com.bloomit.android.ui.components.ScreenHeader
import com.bloomit.android.ui.components.collapsedScreenHeaderHeight
import com.bloomit.android.ui.screen.profilesetup.components.ProfileQuestionCard
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Screen to change the name and the answers of the profile */

data class ProfileEditUiState(
    val name: String,
    val answers: Map<ProfileQuestionType, String>,
    val expanded: ProfileQuestionType? = null,
)

// Draft of the profile, saved only with the save button
class ProfileEditViewModel(
    private val repository: BloomItRepository = AppContainer.repository,
) : ViewModel() {
    private val _state = MutableStateFlow(
        repository.state.value.let { ProfileEditUiState(it.userName, it.profileAnswers) },
    )
    val state: StateFlow<ProfileEditUiState> = _state.asStateFlow()

    fun onNameChange(name: String) = _state.update { it.copy(name = name.take(24)) }

    fun onQuestionClick(type: ProfileQuestionType) =
        _state.update { it.copy(expanded = if (it.expanded == type) null else type) }

    fun onOptionSelected(type: ProfileQuestionType, option: String) =
        _state.update { it.copy(answers = it.answers + (type to option), expanded = null) }

    fun save() = _state.value.let { repository.updateProfile(it.name, it.answers) }
}

@Composable
fun ProfileEditScreen(
    onDone: () -> Unit,
    viewModel: ProfileEditViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ProfileEditContent(
        state = state,
        onNameChange = viewModel::onNameChange,
        onQuestionClick = viewModel::onQuestionClick,
        onOptionSelected = viewModel::onOptionSelected,
        onSave = {
            viewModel.save()
            onDone()
        },
        onBack = onDone,
    )
}

@Composable
private fun ProfileEditContent(
    state: ProfileEditUiState,
    onNameChange: (String) -> Unit,
    onQuestionClick: (ProfileQuestionType) -> Unit,
    onOptionSelected: (ProfileQuestionType, String) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = AppTheme.colors
    val dimens = AppTheme.dimens

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding(),
    ) {
        CollapsingHeaderLayout(
            collapsedHeight = collapsedScreenHeaderHeight(hasBack = true),
            modifier = Modifier.weight(1f),
            header = { fraction, heightModifier ->
                ScreenHeader(
                    title = stringResource(R.string.profile_edit_title),
                    subtitle = stringResource(R.string.profile_edit_subtitle),
                    icon = R.drawable.ic_nav_profile,
                    onBack = onBack,
                    collapseFraction = fraction,
                    modifier = heightModifier,
                )
            },
        ) {
            Column(
                modifier = Modifier.padding(horizontal = dimens.screenPadding),
                verticalArrangement = Arrangement.spacedBy(dimens.spaceM),
            ) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.profile_name_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(dimens.cardCorner),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.primary,
                        focusedLabelColor = colors.primary,
                        unfocusedBorderColor = colors.track,
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface,
                        cursorColor = colors.primary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                ProfileQuestions.all.forEach { question ->
                    val answer = state.answers[question.type]
                    ProfileQuestionCard(
                        title = stringResource(question.type.titleRes()),
                        subtitle = answer?.let { answerLabel(it) } ?: stringResource(question.type.placeholderRes()),
                        icon = question.type.icon(),
                        expanded = state.expanded == question.type,
                        options = question.options,
                        selectedOption = answer,
                        onHeaderClick = { onQuestionClick(question.type) },
                        onOptionClick = { onOptionSelected(question.type, it) },
                    )
                }
            }
        }
        PrimaryButton(
            text = stringResource(R.string.action_save),
            onClick = onSave,
            enabled = state.name.isNotBlank(),
            icon = null,
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = dimens.spaceXl, vertical = dimens.spaceM),
        )
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun ProfileEditPreview() {
    BloomItTheme {
        ProfileEditContent(
            state = ProfileEditUiState("User 1", mapOf(ProfileQuestionType.GOAL to "stay_active")),
            onNameChange = {},
            onQuestionClick = {},
            onOptionSelected = { _, _ -> },
            onSave = {},
            onBack = {},
        )
    }
}
