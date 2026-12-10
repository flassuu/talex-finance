package io.github.flassuu.talex.feature.setup

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.activity.compose.LocalActivity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.locale.AppLanguage
import io.github.flassuu.talex.core.locale.LanguagePreferences
import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.MoneyFormat
import io.github.flassuu.talex.core.result.AppError
import io.github.flassuu.talex.core.result.Outcome
import io.github.flassuu.talex.core.security.PassphrasePolicy
import io.github.flassuu.talex.data.session.AppSessionManager
import io.github.flassuu.talex.domain.model.AccountType
import io.github.flassuu.talex.domain.repository.AccountRepository
import io.github.flassuu.talex.domain.repository.SettingsRepository
import io.github.flassuu.talex.domain.usecase.SeedCategoriesUseCase
import io.github.flassuu.talex.domain.usecase.SeedDemoDataUseCase
import io.github.flassuu.talex.ui.component.AccountTypeSelector
import io.github.flassuu.talex.ui.component.SegmentedListItem
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup
import io.github.flassuu.talex.ui.component.TalexSettingCard
import io.github.flassuu.talex.ui.component.errorMessage
import io.github.flassuu.talex.ui.haptics.Feel
import io.github.flassuu.talex.ui.haptics.LocalTalexHaptics
import io.github.flassuu.talex.ui.component.TalexSegmentedPicker
import io.github.flassuu.talex.ui.motion.shakeOnError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class SetupViewModel @Inject constructor(
    private val session: AppSessionManager,
    private val settingsRepository: SettingsRepository,
    private val seedCategories: SeedCategoriesUseCase,
    private val accounts: AccountRepository,
    private val seedDemoData: SeedDemoDataUseCase,
) : ViewModel() {

    enum class Step { PASSPHRASE, CURRENCY, ACCOUNT, CATEGORIES }

    data class UiState(
        val step: Step = Step.PASSPHRASE,
        val passphrase: String = "",
        val confirm: String = "",
        val currency: CurrencyCode = CurrencyCode.EUR,
        val accountName: String = "",
        val accountType: AccountType = AccountType.CHECKING,
        val accountBalance: String = "",
        val error: AppError? = null,
        val busy: Boolean = false,
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    fun onPassphraseChange(value: String) = _uiState.update { it.copy(passphrase = value, error = null) }

    fun onConfirmChange(value: String) = _uiState.update { it.copy(confirm = value, error = null) }

    fun onCurrencyChange(value: CurrencyCode) = _uiState.update { it.copy(currency = value) }

    fun onAccountNameChange(value: String) = _uiState.update { it.copy(accountName = value, error = null) }

    fun onAccountTypeChange(value: AccountType) = _uiState.update { it.copy(accountType = value) }

    fun onAccountBalanceChange(value: String) = _uiState.update { it.copy(accountBalance = value, error = null) }

    fun continueToCurrency() {
        val state = _uiState.value
        val error = when {
            !PassphrasePolicy.isLongEnough(state.passphrase) -> AppError.PASSPHRASE_TOO_SHORT
            state.passphrase != state.confirm -> AppError.PASSPHRASE_MISMATCH
            else -> null
        }
        if (error != null) {
            _uiState.update { it.copy(error = error) }
            return
        }
        _uiState.update { it.copy(step = Step.CURRENCY, error = null) }
    }

    fun continueToAccount() {
        _uiState.update { it.copy(step = Step.ACCOUNT, error = null) }
    }

    fun continueToCategories() {
        val error = validateAccount(_uiState.value)
        if (error != null) {
            _uiState.update { it.copy(error = error) }
            return
        }
        _uiState.update { it.copy(step = Step.CATEGORIES, error = null) }
    }

    fun finish() {
        if (_uiState.value.busy) return
        val state = _uiState.value
        val error = validateAccount(state)
        if (error != null) {
            _uiState.update { it.copy(error = error) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true, error = null) }
            try {
                when (val result = session.setup(state.passphrase.toCharArray())) {
                    is Outcome.Success -> {
                        settingsRepository.setBaseCurrency(state.currency)
                        seedCategories()
                        createFirstAccount(state)
                        // Drop the passphrase from memory before leaving the wizard.
                        _uiState.update { it.copy(passphrase = "", confirm = "", busy = false) }
                        session.markUnlocked()
                    }

                    is Outcome.Failure -> _uiState.update { it.copy(busy = false, error = result.error) }
                }
            } finally {
                // A failed seed must not leave the finish button disabled forever.
                if (_uiState.value.busy) _uiState.update { it.copy(busy = false) }
            }
        }
    }

    fun startDemo() {
        if (_uiState.value.busy) return
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true, error = null) }
            try {
                when (val result = session.setupDemo()) {
                    is Outcome.Success -> {
                        settingsRepository.setBaseCurrency(CurrencyCode.EUR)
                        seedCategories()
                        seedDemoData()
                        _uiState.update { it.copy(busy = false, passphrase = "", confirm = "") }
                        session.markUnlocked()
                    }

                    is Outcome.Failure -> _uiState.update { it.copy(busy = false, error = result.error) }
                }
            } finally {
                if (_uiState.value.busy) _uiState.update { it.copy(busy = false) }
            }
        }
    }

    private suspend fun createFirstAccount(state: UiState) {
        val name = state.accountName.trim()
        if (name.isEmpty()) return
        val balance = state.accountBalance.trim()
            .takeIf { it.isNotEmpty() }
            ?.let { MoneyFormat.parse(it, state.currency) }
        accounts.createAccount(name, state.accountType, state.currency, balance, LocalDate.now())
    }

    private fun validateAccount(state: UiState): AppError? = when {
        state.accountName.trim().length > MAX_ACCOUNT_NAME_LENGTH -> AppError.NAME_TOO_LONG
        state.accountBalance.isNotBlank() &&
            MoneyFormat.parse(state.accountBalance, state.currency) == null -> AppError.AMOUNT_INVALID
        else -> null
    }

    companion object {
        const val MAX_ACCOUNT_NAME_LENGTH = 60
    }
}

@Composable
fun SetupScreen(viewModel: SetupViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalTalexHaptics.current
    val context = LocalContext.current
    val activity = LocalActivity.current
    var language by remember { mutableStateOf(LanguagePreferences.get(context)) }

    LaunchedEffect(state.step) {
        if (state.step != SetupViewModel.Step.PASSPHRASE) haptics?.perform(Feel.ToggleOn)
    }
    LaunchedEffect(state.error) {
        if (state.error != null) haptics?.perform(Feel.Reject)
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 24.dp)
                    .shakeOnError(state.error),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TalexSegmentedPicker(
                    options = AppLanguage.entries,
                    selected = language,
                    label = { languageLabel(it) },
                    onSelect = { chosen ->
                        language = chosen
                        LanguagePreferences.set(context, chosen)
                        activity?.recreate()
                    },
                    modifier = Modifier.widthIn(max = 480.dp),
                )
                Spacer(Modifier.height(20.dp))
                SetupBrand(step = state.step)
                Spacer(Modifier.height(32.dp))
                when (state.step) {
                    SetupViewModel.Step.PASSPHRASE -> PassphraseStep(state, viewModel)
                    SetupViewModel.Step.CURRENCY -> CurrencyStep(state, viewModel)
                    SetupViewModel.Step.ACCOUNT -> AccountStep(state, viewModel)
                    SetupViewModel.Step.CATEGORIES -> CategoriesStep(state, viewModel)
                }
            }
        }
    }
}

@Composable
private fun languageLabel(language: AppLanguage): String = stringResource(
    when (language) {
        AppLanguage.SYSTEM -> R.string.language_system
        AppLanguage.ENGLISH -> R.string.language_english
        AppLanguage.UKRAINIAN -> R.string.language_ukrainian
        AppLanguage.GERMAN -> R.string.language_german
    },
)

@Composable
private fun SetupBrand(step: SetupViewModel.Step) {
    Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.ExtraBold,
        )
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SetupViewModel.Step.entries.forEach { entry ->
                val reached = entry.ordinal <= step.ordinal
                val color by animateColorAsState(
                    targetValue = if (reached) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    animationSpec = tween(durationMillis = 220),
                    label = "setupProgress",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(color),
                )
            }
        }
    }
}

@Composable
private fun SetupStepHeader(title: String, subtitle: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.headlineLarge,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(10.dp))
    Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(28.dp))
}

@Composable
private fun SetupError(error: AppError?) {
    if (error == null) return
    Spacer(Modifier.height(10.dp))
    Text(
        text = errorMessage(error),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun SetupPrimaryAction(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp).height(52.dp),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun PassphraseStep(state: SetupViewModel.UiState, viewModel: SetupViewModel) {
    SetupStepHeader(
        title = stringResource(R.string.setup_title),
        subtitle = stringResource(R.string.setup_passphrase_subtitle),
    )
    OutlinedTextField(
        value = state.passphrase,
        onValueChange = viewModel::onPassphraseChange,
        label = { Text(stringResource(R.string.passphrase_label)) },
        supportingText = { Text(stringResource(R.string.passphrase_hint)) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Next,
        ),
        modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp),
    )
    Spacer(Modifier.height(12.dp))
    OutlinedTextField(
        value = state.confirm,
        onValueChange = viewModel::onConfirmChange,
        label = { Text(stringResource(R.string.passphrase_confirm_label)) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { viewModel.continueToCurrency() }),
        modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp),
    )
    SetupError(state.error)
    Spacer(Modifier.height(28.dp))
    SetupPrimaryAction(
        label = stringResource(R.string.continue_action),
        enabled = !state.busy,
        onClick = viewModel::continueToCurrency,
    )
    Spacer(Modifier.height(20.dp))
    TalexSettingCard(modifier = Modifier.widthIn(max = 480.dp)) {
        Text(
            text = stringResource(R.string.setup_demo_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        FilledTonalButton(
            onClick = viewModel::startDemo,
            enabled = !state.busy,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Text(stringResource(R.string.setup_demo_action))
        }
    }
}

@Composable
private fun CurrencyStep(state: SetupViewModel.UiState, viewModel: SetupViewModel) {
    SetupStepHeader(
        title = stringResource(R.string.base_currency_title),
        subtitle = stringResource(R.string.setup_currency_subtitle),
    )
    Column(
        modifier = Modifier.widthIn(max = 480.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CurrencyCode.common.chunked(3).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { code ->
                    FilterChip(
                        selected = code == state.currency,
                        onClick = { viewModel.onCurrencyChange(code) },
                        label = { Text(code.value) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(28.dp))
    SetupPrimaryAction(
        label = stringResource(R.string.continue_action),
        enabled = !state.busy,
        onClick = viewModel::continueToAccount,
    )
}

@Composable
private fun AccountStep(state: SetupViewModel.UiState, viewModel: SetupViewModel) {
    SetupStepHeader(
        title = stringResource(R.string.setup_account_title),
        subtitle = stringResource(R.string.setup_account_subtitle),
    )
    OutlinedTextField(
        value = state.accountName,
        onValueChange = viewModel::onAccountNameChange,
        label = { Text(stringResource(R.string.account_name_label)) },
        supportingText = { Text(stringResource(R.string.setup_account_skip_hint)) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp),
    )
    Spacer(Modifier.height(12.dp))
    AccountTypeSelector(
        selected = state.accountType,
        onSelect = viewModel::onAccountTypeChange,
        modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp),
    )
    Spacer(Modifier.height(12.dp))
    OutlinedTextField(
        value = state.accountBalance,
        onValueChange = viewModel::onAccountBalanceChange,
        label = { Text(stringResource(R.string.account_starting_balance_label)) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp),
    )
    SetupError(state.error)
    Spacer(Modifier.height(28.dp))
    SetupPrimaryAction(
        label = stringResource(R.string.continue_action),
        enabled = !state.busy,
        onClick = viewModel::continueToCategories,
    )
}

@Composable
private fun CategoriesStep(state: SetupViewModel.UiState, viewModel: SetupViewModel) {
    SetupStepHeader(
        title = stringResource(R.string.setup_categories_title),
        subtitle = stringResource(R.string.setup_categories_subtitle),
    )
    val defaults = listOf(
        R.string.category_food,
        R.string.category_transport,
        R.string.category_housing,
        R.string.category_health,
        R.string.category_shopping,
        R.string.category_entertainment,
    )
    TalexSegmentedGroup(modifier = Modifier.widthIn(max = 480.dp)) {
        defaults.forEachIndexed { index, res ->
            SegmentedListItem(
                title = stringResource(res),
                index = index,
                count = defaults.size,
                leadingIcon = Icons.Rounded.Check,
            )
        }
    }
    SetupError(state.error)
    Spacer(Modifier.height(28.dp))
    SetupPrimaryAction(
        label = stringResource(R.string.finish_action),
        enabled = !state.busy,
        onClick = viewModel::finish,
    )
}
